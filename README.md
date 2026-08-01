# Pesticide Guide V3 — Cloud Build

This project is configured for phone-only APK building with GitHub Actions.

1. Create a GitHub repository.
2. Upload the contents of this project to the repository root.
3. Open the repository's Actions tab.
4. Select "Build Pesticide Guide APK".
5. Run the workflow.
6. Download the APK artifact from the completed workflow run.

No laptop or Android Studio is required for the cloud build.

Backup is user-controlled: Create Backup opens Android's file picker; choose Google Drive to save the JSON backup. Restore reads the JSON backup back into the app.
