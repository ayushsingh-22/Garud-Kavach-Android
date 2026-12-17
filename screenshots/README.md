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

## Capturing from an emulator or device

With the app open on the screen you want, run from the `android/` folder:

```bash
adb exec-out screencap -p > screenshots/01-superadmin-overview.png
```

## Tips for a consistent grid

- Use the same device/emulator for all nine (e.g. `Medium_Phone_API_37.0`) so every image has the same size.
- Use the same theme (light) for all, and scroll to the top of each screen.
- Hide personal data: use test accounts, not real customer or guard details.
