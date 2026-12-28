# Alarmo

This code lives in two GitHub repositories with identical history:

- `thecomet25/Alarmo` (private)
- `thecomet25/Alarmo-PublicApp` (public, for sharing)

Push every change on `main` to **both**, so they stay identical. Each one builds and publishes its own
"Alarmo build N" release; N is the commit count plus 21, so both give the same commit the same number.

Never commit the signing key (`app/alarmo.keystore`) or `keystore.properties`. CI restores the key from
the `ALARMO_KEYSTORE_BASE64` and `ALARMO_KEYSTORE_PASSWORD` secrets, set in both repositories.

Every change people will notice gets an entry in `app/src/main/java/com/alarmo/update/Changelog.kt` (next id, plain
words). The app shows new entries once after an update ("What's new").
