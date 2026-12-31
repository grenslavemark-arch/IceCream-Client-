# Xen Client

A client-side Minecraft Fabric mod for Minecraft **26.2**.

## Requirements

- Java 25
- Gradle 9.5.1 (or use the GitHub Actions build)
- Minecraft 26.2 with Fabric Loader 0.20.1+ and Fabric API

## Build locally

From the repository root, run:

```bash
gradle --no-daemon clean build
```

The compiled mod JAR will be created in `build/libs/`. Copy the JAR into your Minecraft `mods` folder alongside Fabric Loader and the matching Fabric API.

## Build on GitHub

1. Create a new GitHub repository.
2. Extract this project and push its contents to the repository's `main` branch.
3. Open the **Actions** tab. The **Build Xen Client** workflow runs on pushes and pull requests.
4. Open the completed workflow run and download the `XenClient-...` artifact. It contains the compiled JAR from `build/libs/`.

Pushing a tag beginning with `v` also triggers a build. The workflow currently uploads an Actions artifact; it does not publish a GitHub Release automatically.
