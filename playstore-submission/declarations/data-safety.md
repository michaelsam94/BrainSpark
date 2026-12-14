# Data safety — answers for BrainSpark: 3-Min Focus Games

Play Console → Policy → App content → Data safety. Answers cover data the app sends off the device and the SDKs in the release build: Firebase Authentication, Cloud Firestore, and Google Sign-In. There is no Analytics, Crashlytics, AdMob, or billing SDK in the app module.

Google hosts authentication and the database. Under Play's definition, a service provider acting on the developer's behalf is not "shared". The privacy policy still names Firebase so users can see where data is stored.

## Overview
| Question | Answer |
|---|---|
| Does the app collect or share any required user data types? | Yes |
| Is all user data encrypted in transit? | Yes (HTTPS/TLS only; cleartext is not enabled) |
| Do you provide a way for users to request data deletion? | Yes — Insights → Account → Delete account, and https://michaelsam94.github.io/brainspark-privacy/account-deletion.html |
| Account creation methods | OAuth (Google Sign-In). No username/password. |
| Delete account URL | https://michaelsam94.github.io/brainspark-privacy/account-deletion.html |
| Independent security review (MASA) | No |

## Data types
| Category → type | Collected | Shared | Ephemeral | Required/Optional | Purposes | Source |
|---|---|---|---|---|---|---|
| Personal info → Name | Yes | No | No | Required | Account management, App functionality | Google Sign-In; stored as the profile display name |
| Personal info → Email address | Yes | No | No | Required | Account management | Google Sign-In / Firebase Authentication |
| Personal info → User IDs | Yes | No | No | Required | Account management, App functionality | Firebase Authentication user ID |
| Health and fitness → Health info | Yes | No | No | Optional | App functionality | User-entered fasting and supplement habits. Not from sensors. |
| Health and fitness → Fitness info | Yes | No | No | Optional | App functionality | User-entered steps, hydration, and focus minutes. Not from sensors. |
| App activity → App interactions | Yes | No | No | Optional | App functionality | Focus-session scores, accuracy, duration, and reaction time |
| App activity → Other user-generated content | Yes | No | No | Optional | App functionality | Habit titles the user writes |

Not collected: address, phone, location, photos, video, audio, files, contacts, calendar, messages, financial info, crash logs, diagnostics, advertising ID, or a list of installed apps. Habit values are typed by the user. The app has no analytics SDK.

Firebase may still attach its own service identifiers inside Authentication requests. This form does not add a Device ID row because the app does not read the advertising ID and does not depend on Firebase Analytics. If Play's SDK review flags an installation identifier, add Device or other IDs as collected for App functionality, not shared, not used for ads.
