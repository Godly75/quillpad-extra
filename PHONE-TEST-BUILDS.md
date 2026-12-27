# Phone test APKs

Build independently installable ARM test APKs with:

```text
gradle :app:assemblePhoneTest -PphoneTest=true
```

This opt-in build uses release optimization and the local Android debug signing key. It uses the `.debug` application ID, matching the debug test application. The two outputs target arm64-v8a and armeabi-v7a respectively. Choose one matching the phone's CPU architecture. The universal debug and release builds remain available through their normal tasks.

These test APKs are unsuitable for production distribution. A different signing key prevents an in-place update of an existing installation with the same application ID. Export any important notes before considering removal of an existing installation.
