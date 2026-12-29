package com.example.keycloak.workflow;

import org.keycloak.Config;
import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.models.workflow.ResourceType;
import org.keycloak.models.workflow.WorkflowStepProviderFactory;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.provider.ProviderConfigurationBuilder;

import java.util.List;
import java.util.Set;

public class RunScriptStepProviderFactory implements WorkflowStepProviderFactory<RunScriptStepProvider> {

    public static final String ID = "run-script";

    private static final List<ProviderConfigProperty> CONFIG_PROPERTIES = ProviderConfigurationBuilder.create()
        .property()
            .name(RunScriptStepProvider.CONFIG_SCRIPT)
            .label("Script Path")
            .helpText("Absolute path to the executable script on the Keycloak host/container.")
            .type(ProviderConfigProperty.STRING_TYPE)
            .required(true)
            .add()
        .property()
            .name(RunScriptStepProvider.CONFIG_ARGS)
            .label("Script Arguments")
            .helpText("Optional space-separated arguments passed to the script (supports single/double quotes).")
            .type(ProviderConfigProperty.STRING_TYPE)
            .add()
        .property()
            .name(RunScriptStepProvider.CONFIG_TIMEOUT)
            .label("Timeout (seconds)")
            .helpText("Maximum execution time before killing the process.")
            .type(ProviderConfigProperty.STRING_TYPE)
            .defaultValue("10")
            .add()
        .build();

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public RunScriptStepProvider create(KeycloakSession session, ComponentModel model) {
        return new RunScriptStepProvider(session, model);
    }

    @Override
    public Set<ResourceType> getSupportedResourceTypes() {
        return Set.of(ResourceType.USERS);
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return CONFIG_PROPERTIES;
    }

    @Override
    public String getHelpText() {
        return "Executes an external script for the target user.";
    }

    @Override
    public void init(Config.Scope config) {
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }
}
