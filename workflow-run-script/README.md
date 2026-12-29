# Workflow Run Script

Adds the ability to run a script/command with the "run-script" uses action.

Available options:

* ```script```: full path to an executable script
* ```args```: arguments to pass in to the script
* ```timeoutSeconds```: how much time for a timeout

## Example Workflow

```yaml
name: Run onboarding script on user creation
on: user-created
steps:
  - uses: run-script
    with:
      script: /opt/keycloak/scripts/onboard.sh
      args: '--role default-user --greeting "Welcome aboard"'
      timeoutSeconds: "3"
```

## Environment Variables

These environment variables are set for each invocation of the script:

* KC_REALM
* KC_USER_ID
* KC_USERNAME
* KC_EMAIL

## Important Runtime Caveats

* Keep script execution fast: Keycloak's workflow executor enforces a default step timeout (5 seconds unless adjusted) and runs steps on an asynchronous worker pool. If your script takes longer than a few seconds, have the shell script spawn a detached background job (nohup /path/to/worker.sh "$@" >/dev/null 2>&1 &) and exit 0 immediately.
* Container restrictions: Official Keycloak container images are minimal and lack shells/utilities like curl, jq, or python3. Ensure your script uses /bin/sh or a binary/interpreter present in your image.
