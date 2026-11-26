/** Replace with the Play Store listing when it exists. Empty keeps the GitHub release. */
export const PLAY_STORE_URL = "";

export const ANDROID_RELEASE_URL =
  "https://github.com/bysaint-d/Miyav/releases/latest";

export const GITHUB_URL = "https://github.com/bysaint-d/Miyav";

export const UNSPLASH_URL = "https://unsplash.com";

export function androidDownloadUrl() {
  return PLAY_STORE_URL || ANDROID_RELEASE_URL;
}
