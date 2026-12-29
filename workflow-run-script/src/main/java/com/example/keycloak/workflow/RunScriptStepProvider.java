package com.example.keycloak.workflow;

import org.jboss.logging.Logger;
import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.workflow.WorkflowExecutionContext;
import org.keycloak.models.workflow.WorkflowExecutionException;
import org.keycloak.models.workflow.WorkflowStepProvider;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class RunScriptStepProvider implements WorkflowStepProvider {

    private static final Logger LOG = Logger.getLogger(RunScriptStepProvider.class);
    public static final String CONFIG_SCRIPT = "script";
    public static final String CONFIG_ARGS = "args";
    public static final String CONFIG_TIMEOUT = "timeoutSeconds";

    // Splits on whitespace unless enclosed in single or double quotes
    private static final Pattern ARG_PATTERN = Pattern.compile("[^\\s\"']+|\"([^\"]*)\"|'([^']*)'");

    private final KeycloakSession session;
    private final ComponentModel model;

    public RunScriptStepProvider(KeycloakSession session, ComponentModel model) {
        this.session = session;
        this.model = model;
    }

    @Override
    public void run(WorkflowExecutionContext context) {
        String scriptPath = model.get(CONFIG_SCRIPT);
        if (scriptPath == null || scriptPath.isBlank()) {
            throw new WorkflowExecutionException("[workflow-run-script] Missing required 'script' configuration property.");
        }

        String rawArgs = model.get(CONFIG_ARGS);
        long timeout = Long.parseLong(model.get(CONFIG_TIMEOUT, "10"));
        RealmModel realm = session.getContext().getRealm();
        String userId = context.getResourceId();
        UserModel user = session.users().getUserById(realm, userId);

        if (user == null) {
            LOG.warnf("[workflow-run-script] User %s not found in realm %s; skipping script.", userId, realm.getName());
            return;
        }

        try {
            List<String> command = new ArrayList<>();
            command.add(scriptPath);

            // Append custom arguments from workflow configuration first
            if (rawArgs != null && !rawArgs.isBlank()) {
                command.addAll(parseArgs(rawArgs));
            }

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);

            Map<String, String> env = pb.environment();
            env.put("KC_REALM", realm.getName());
            env.put("KC_USER_ID", user.getId());
            env.put("KC_USERNAME", user.getUsername() != null ? user.getUsername() : "");
            env.put("KC_EMAIL", user.getEmail() != null ? user.getEmail() : "");

            Process process = pb.start();
            String output;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                output = reader.lines().collect(Collectors.joining("\n"));
            }

            boolean finished = process.waitFor(timeout, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new WorkflowExecutionException("[workflow-run-script] Script timed out after " + timeout + "s: " + scriptPath);
            }

            int exitCode = process.exitValue();
            if (exitCode != 0) {
                throw new WorkflowExecutionException(
                    "[workflow-run-script] Script exited with code " + exitCode + ": " + output
                );
            }

            LOG.infof("[workflow-run-script] Executed script %s for user %s. Output: %s", scriptPath, user.getUsername(), output);
        } catch (WorkflowExecutionException e) {
            throw e;
        } catch (Exception e) {
            LOG.errorf(e, "Failed to execute script: %s", scriptPath);
            throw new WorkflowExecutionException("[workflow-run-script] Failed to execute script: " + scriptPath + " (" + e.getMessage() + ")");
        }
    }

    private List<String> parseArgs(String rawArgs) {
        List<String> args = new ArrayList<>();
        Matcher matcher = ARG_PATTERN.matcher(rawArgs);
        while (matcher.find()) {
            if (matcher.group(1) != null) {
                args.add(matcher.group(1));
            } else if (matcher.group(2) != null) {
                args.add(matcher.group(2));
            } else {
                args.add(matcher.group());
            }
        }
        return args;
    }

    @Override
    public void close() {
    }
}
