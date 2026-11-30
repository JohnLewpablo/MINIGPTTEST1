# Build MiniGPT using only your Android phone

This project includes a GitHub Actions workflow that builds the APK on GitHub's cloud runner. You do not need Android Studio or a computer. You do need a GitHub account and an internet connection for the initial upload/build/download. The finished app can run offline after the GGUF model is downloaded and imported.

## Steps

1. In your phone browser, sign in to https://github.com and create a **new public repository** named `MiniGPT`. Public is the simplest option for GitHub Actions on a free account. Do not add a README, license, or .gitignore when creating it.
2. Download and extract `MiniGPT-HONOR200Pro-PhoneBuild.zip` on your phone using Files or ZArchiver.
3. Open the new repository on GitHub. Choose **Add file → Upload files**. Upload the *contents* of the extracted `MiniGPT` folder (including the hidden `.github` folder). If the mobile page does not show hidden folders, use GitHub's web upload in desktop-site mode or the GitHub mobile app's browser upload alternative; the workflow file must land at `.github/workflows/android-apk.yml`.
4. Commit the upload to the `main` branch.
5. Open the repository's **Actions** tab. If prompted, enable GitHub Actions. Select **Build MiniGPT APK**, tap **Run workflow**, choose `main`, and run it.
6. Wait for the workflow to finish. If it succeeds, open that run, scroll to **Artifacts**, and download `MiniGPT-debug-apk`.
7. Extract the downloaded artifact ZIP. It contains `app-debug.apk`. Tap it to install. If Android asks, allow your browser or file manager to **Install unknown apps** for this installation, then retry.
8. Download the Qwen3 GGUF model separately, import it in MiniGPT, and then switch off Wi-Fi/mobile data to test offline chat.

## Important

- The APK build and the model are separate downloads. The model is several GB and is not inside the APK.
- This workflow fetches the current llama.cpp source during each build. Its C/C++ API can change; if the build fails, open the failed Actions run, copy the first meaningful compiler error (or download the build log), and share it so the source can be adjusted.
- A successful cloud build does not prove the app works on every device. Install and test on the HONOR 200 Pro. The starter uses CPU inference and conservative initial settings.
- Keep the GitHub repository private if you do not want the source code public, subject to your GitHub plan's Actions limits.
