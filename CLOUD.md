# Cloud deployment

This package is deployment-ready, not already hosted. An account with a Java or Docker host must deploy it before there is a public URL.

The assignment uses in-memory data and no database. The public demo is unauthenticated. Use only made-up sample records: all visitors can read and modify them, and all records disappear on restart or redeployment. Keep the service at one replica. The home page creates a new sample scenario whenever you run the demo.

## Render using a GitHub repository

1. Make a new GitHub repository and push the source using the README steps. Start at the folder containing the Dockerfile; `dist/` is ignored and not needed on Render.
2. In Render, connect that repository and create a **Web Service** with the **Docker** runtime. Set the health check path to `/actuator/health`. Or use **New > Blueprint** to use the provided `render.yaml` (which selects the Free plan).
3. Wait until the deploy reports **Live**, then open its provided HTTPS URL. Open `/actuator/health` and run all four demo steps before sharing the link.
4. Use the public service URL as **Live Demo URL**. Share the GitHub URL and recorded walkthrough separately if required by the assignment.

The Free instance works without a laptop but sleeps after inactivity and takes time to wake. Paid compute that does not sleep is a separate choice. Verify the host terms before enabling billing: https://render.com/docs/free and https://render.com/hosting/docker.

## Railway using a local folder

Railway can build from this folder using the supplied Dockerfile. With the CLI installed and signed into your authorized Railway account, run `railway init` and then `railway up` from the folder containing the Dockerfile. Configure a public domain in the service's Networking settings. Confirm pricing and plan limits before deployment, and verify the same health endpoint and demo steps against the HTTPS URL: https://docs.railway.com/guides/cli and https://docs.railway.com/guides/public-networking.

Both hosts can set `PORT` automatically. The app defaults to port 8080 and uses the host port when supplied; the container starts with Spring's `prod` profile.
