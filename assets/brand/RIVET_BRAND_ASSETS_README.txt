RIVET BRAND ASSETS
=================

Files
-----
rivet_aliya_launcher_icon_1024.png  High-resolution square launcher-icon artwork.
rivet_aliya_launcher_icon_512.png   512px launcher-icon artwork.
rivet_splash_reference_1080x1920.png Static vertical splash-screen visual reference.
rivet_splash_animation_preview.gif  9-frame animated splash concept preview.

Implementation notes
--------------------
1. Use the 1024px icon as the source artwork. Create Android adaptive launcher icon foreground/background resources and keep Aliya's face inside the adaptive-icon safe zone. Do not simply stretch the entire concept board into the icon.
2. Treat the GIF as a motion reference, not the production splash implementation. It is a 9-frame, 309x553 concept preview. Recreate the animation natively in the app for crisp scaling and accessibility.
3. For Android 12+, use the Android SplashScreen API for the system launch transition. After the first screen is ready, show a short in-app Compose splash/intro only when appropriate. Do not artificially delay the user or block startup just to finish an animation.
4. Suggested native animation sequence: dark graphite background; cyan scan ring and R mark fade/scale in; Aliya rises slightly; antenna tip powers on; eyes illuminate; one blink; she gives a brief sideways tsundere glance; logo glow settles; transition into Home.
5. Keep the intro around 1.4-1.8 seconds when startup is ready. If initialization takes longer, show a restrained real loading state. Never show a fabricated percentage.
6. Respect reduced-motion settings: replace the sequence with a simple fade/static brand mark.
7. Keep the mascot artwork and silhouette consistent with Aliya's expressions elsewhere in Rivet.
