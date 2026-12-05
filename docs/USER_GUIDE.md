# Tracmio User Guide

**Tracmio 16.13 · Finance & Expenses Tracker**  
**Android package:** `com.tracmio.app`  
**Minimum Android:** 8.0 (API 26) · **Target Android:** 15 (API 35)

Tracmio is an offline-first personal finance app. Your ledger is stored locally on the device. No account sign-in or cloud account is required.

## First launch

1. Open Tracmio and complete the welcome flow.
2. Enter the display name and choose the currency used for your dashboard.
3. Select a dashboard layout if the first-run layout chooser is shown.
4. Review the dashboard before entering real financial records.

## Daily money tracking

- Use the add action to record income or an expense.
- Choose the account, category, date and amount, then save.
- Use the transaction list to filter and sort entries, inspect date-grouped activity, and export supported reports.
- Use Transfers for movement between your own accounts. A transfer is not income or an expense.
- Use Borrow and Lend entries to track money owed to you or by you.

## Accounts and budgets

- Create accounts for cash, bank balances and other wallets you want to track.
- Use account details to review balances and account activity.
- Create category budgets and review progress from the budget tools.
- Use goals to track planned savings.
- Review credit-card billing details and utilization from the credit-card tools.

## Reports and planning

- Open Reports to review cash flow and spending by period.
- Use the available planning tools for goals, loans, subscriptions, recurring costs and custom trackers.
- Check figures against your source statements. Tracmio is a tracking tool and does not connect to your bank to independently verify balances.

## Appearance and accessibility

- Open Theme Studio from the Tools Hub or Settings.
- Choose a theme preset, glass UI style, wallpaper and animation style.
- Custom primary and secondary accent colors are available in the theme settings.
- Adjust UI scale and reduce motion if animations are uncomfortable.
- Theme changes affect presentation, not your financial records.

## Reminders and notifications

- Enable the daily reminder and choose a time in reminder settings.
- Enable monthly encrypted-backup reminders if you want a recurring backup prompt.
- Android 13 and later require notification permission. If notifications are disabled at the Android system level, Tracmio cannot display them.
- Android notification-channel settings can override the app's preferred sound, vibration and importance.
- Reminders are prompts to review your records. They are not bank alerts and should not be treated as verified spending or balance insights.

## Backup and restore

- Open the backup or vault tool in the app.
- Create an encrypted backup and save it somewhere you control.
- Keep the recovery information separate and private.
- Test restore with a safe copy before relying on a backup as your only recovery method.
- Never share an unencrypted backup or recovery key publicly.

## App lock and privacy

- Configure the app lock and recovery options from Security settings.
- Keep your PIN and recovery key private.
- Review Android permissions in system settings. Camera access is only needed for camera-based receipt capture; photo selection can use Android's system picker.

## Troubleshooting

- **No reminders:** check Android notification permission, the Tracmio notification channel, battery restrictions and the reminder schedule.
- **Reminder time changed after reboot:** open Tracmio and verify the saved reminder settings; ensure the app is allowed to run scheduled reminders.
- **Theme not applied:** reopen Theme Studio, select the preset again and save/apply it.
- **Backup cannot be restored:** confirm the file is complete and belongs to a compatible Tracmio backup version. Do not overwrite your only current data before validating a restore.

## Important limitations

- Tracmio is offline-first. It does not automatically synchronize records across devices.
- Notifications and reminders depend on Android OS permission and scheduling behavior.
- This guide describes the current app feature areas. Exact labels and available actions can vary by build.
