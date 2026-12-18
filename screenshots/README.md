# Screenshots

Images used by the **📱 App Screens** grid in the main [README](../README.md).
Save each screenshot here with **exactly** these file names:

| File | Role | Screen |
|------|------|--------|
| `01-superadmin-overview.png` | Super Admin | Overview |
| `02-superadmin-live-map.png` | Super Admin | Live Map |
| `03-manager-overview.png` | Manager | Operations Overview |
| `04-manager-audit-logs.png` | Manager | Audit Logs |
| `05-hr-guard-directory.png` | HR | Guard Directory |
| `06-hr-payroll.png` | HR | Payroll |
| `07-finance-dashboard.png` | Finance | Dashboard (revenue / P&L) |
| `08-customer-new-booking.png` | Customer | Book a Service |
| `09-customer-my-bookings.png` | Customer | My Bookings |

## How these were captured

All nine come from the app's built-in **demo mode**, so they show sample data only. They were taken on the `Medium_Phone_API_37.0` emulator in light theme, then resized to 720×1600.

To retake one, open the role with a deep link, go to the screen, and capture it. Run these from the `android/` folder:

```bash
adb shell am start -a android.intent.action.VIEW -d "garudkavach://demo/superadmin"   # or manager | hr | finance | customer
adb exec-out screencap -p > screenshots/01-superadmin-overview.png
```

For a clean status bar (fixed clock, full battery, no notification icons), turn on Android's system UI demo mode first:

```bash
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0930
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
```
