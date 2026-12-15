# Account tab (Android) – design

## Intent
Add a 5th bottom-nav tab, **Account**, matching the user's iOS-style screenshots: a profile card on top, then a General / Account segmented switch. Gives students one place for appearance, integrations, privacy, their follow graph and sign-out.

## Decided by the user
- Followers / Following are **real, stored in Firebase**. No Follow button is added anywhere yet, so the lists start empty until one exists.
- Calendar Sync **asks per event**: when on, applying to a KONKT post of category "Event" opens the phone calendar's "new event" screen pre-filled; the student taps Save. No calendar permission.

## Approaches considered
1. **Privacy in the user's Firestore doc, follows in a new `follows` collection, theme + calendar toggle on the device** (chosen). Privacy has to be visible to other users, so it lives in Firestore; theme and calendar are per-phone preferences.
2. Everything in Firestore. Theme would follow the account across phones, but the app would flash the wrong theme until Firestore loads.
3. Everything on the device. Privacy switches would be meaningless to other users.

## Layout (top to bottom)
- **Profile card**: monogram avatar, full name, email, role pill (STUDENT / admin role), lock + "Private" or globe + "Public" (from Public Profile).
- **Segmented control**: General | Account.
- **General**
  - *Appearance*: Theme: System / Light / Dark (segmented). Applies instantly, app-wide.
  - *Integrations*: Calendar Sync switch, "Auto-add applied events to phone calendar".
- **Account**
  - *Privacy & Visibility*: Public Profile ("Only followers see your profile" when off), Show Full Name, Show Gender, Show Roll Number.
  - *Followers (n)*: collapsible list; each row shows initials, name, "roll · year", **Remove**.
  - *Following (n)*: collapsible list; each row shows the same, **Unfollow**.
  - Empty lists say so ("No followers yet").
  - **Sign Out** button (with confirm dialog).

## Data
- `users/{uid}` gets four booleans, merged: `isPublic` (default false), `showFullName` (false), `showGender` (false), `showRollNo` (true).
- New collection `follows/{followerId}_{followeeId}` with `followerId, followerName, followerRoll, followerYear, followeeId, followeeName, followeeRoll, followeeYear, createdAt`. Followers = `followeeId == me`; Following = `followerId == me`. Remove = delete `{them}_{me}`; Unfollow = delete `{me}_{them}`.
- Device prefs (SharedPreferences): `themeMode` (system/light/dark, default system), `calendarSync` (default on).

## Other changes
- Sign Out moves from the KONKT header to Account (one place to sign out).
- Department admins also get the Account tab; their landing tab stays their department.
- Status bar icon colours follow the chosen theme, not only the phone's.

## Constraints / known gaps
- Firebase security rules are not in the repo and already block KONKT reads; they must allow reading/writing your own `follows` docs and the new `users` fields. Rules text is handed to the user with the change.
- There is no gender field in profiles; "Show Gender" only stores the preference.
- KONKT posts have no date/time, so the calendar screen opens with the post title/description and the calendar app's default time.

## Left to the builder
Exact icons, spacing and copy beyond what's above, following the existing Material components (`AppScaffold`, `AppCard`, `ChoiceChips`, `ConfirmDialog`).
