Signing key for the phone and watch APKs. Both apps must be signed with the same key so the
Wear Data Layer lets them talk to each other, and every build must use it so updates install
over the previous version.

It's committed because this is a private, sideloaded personal app. If the app is ever published,
replace it with a key kept outside the repo (for example a GitHub Actions secret).
