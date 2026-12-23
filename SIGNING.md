# Signing

munyuk release builds are signed with munyuk's own key, never a debug key.

- Certificate: `CN=Irvan Putra, O=vanipy, C=ID`, RSA 4096, valid until 2054-05-10.
- Certificate SHA-256: `03:A2:AE:2F:F7:7A:32:13:63:16:05:03:A3:3C:A2:84:6A:B7:4D:3D:1E:13:5D:44:EA:06:75:EE:C8:72:4C:83`
- Public key SHA-256: `1A:47:1C:56:5E:D3:15:E3:51:29:0F:7F:44:C0:A1:78:F2:FB:96:E3:C1:41:80:F1:DA:B9:3B:4B:0C:8D:FB:B8`

The keystore is never in this repo. It lives in two places:

- GitHub Actions secrets of this repo: `MUNYUK_SIGNING_KEYSTORE_BASE64`, `MUNYUK_SIGNING_STORE_PASSWORD`, `MUNYUK_SIGNING_KEY_ALIAS`, `MUNYUK_SIGNING_KEY_PASSWORD`. The `release` workflow writes it to a temporary file, builds, and checks the signature before uploading anything.
- A cold copy: `munyuk-signing-key-backup.txt` in the private `cadang` repo, GPG-encrypted with the recovery password saved in the vault as "munyuk signing-key recovery backup password".

A local build signs the same way, with the keystore path and passwords in the environment:

```
MUNYUK_KEYSTORE=/path/to/munyuk.jks \
MUNYUK_STORE_PASSWORD=... MUNYUK_KEY_ALIAS=munyuk MUNYUK_KEY_PASSWORD=... \
gradle :app:assembleRelease
```

The key must never be replaced. A new key means a different app identity to Android, so an update would not install over the old one.
