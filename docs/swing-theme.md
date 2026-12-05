# Shared Swing theme

Use `Hotel.ui.AppTheme` for new or redesigned screens. Department is the first working example. Apply these styles to each screen as it is updated.

## Screen layout

Use a dark teal title bar, a light page background and white tables. Use the system Dialog font so the app runs with the fonts in the JDK. Body text is 20 points and screen titles are 34 points. Leave 24 pixels at the page edges and 16 pixels between sections.

Use a layout manager. Keep scrollable content in the center and navigation in the footer. Give each field a visible label, associate it with its control using `setLabelFor`, and keep keyboard focus visible. Show validation feedback beside the relevant control when possible. Use a Swing dialog on the event thread for a failed operation. Disable a submit action while a write is pending.

## Using the components

```java
JLabel title = AppTheme.heading("Rooms");
JButton save = AppTheme.button("Save", true);
JButton back = AppTheme.button("Back", false);
JScrollPane rooms = AppTheme.tablePane(table);
```

Use a primary button for the main action and a secondary button for Back or Cancel. Apply the heading to a panel with the theme's teal background. Table headers remain visible while scrolling. Use a read-only model for lists and align numeric columns to the right. Load image resources with `AppTheme.icon("favicon.png")`.

## Department example

The captures show the Swing content area. The after captures use outer window sizes of 1024 × 768 and 1366 × 768. Each displays five rows from a copy of the demo database. The Back button closed the window at both sizes.

[Original screen](ui/department/department-before.png) · [1024 × 768](ui/department/department-1024.png) · [1366 × 768](ui/department/department-1366.png)

## Room and guest lists

Room, RoomSearch and CustomerInfo use the shared layout and table styles. Amounts are right-aligned, headers scroll with their columns, and the footer keeps navigation and the current status visible. Existing services, filters and read-only models are unchanged.

| Screen | Before theme update | 1024 × 768 | 1366 × 768 layout |
| --- | --- | --- | --- |
| Rooms | [Before](ui/room/room-before.png) | [After](ui/room/room-1024.png) | [After](ui/room/room-1366.png) |
| Room search | [Before](ui/room-search/room-search-before.png) | [After](ui/room-search/room-search-1024.png) | [After](ui/room-search/room-search-1366.png) |
| Customers | [Before](ui/customer-info/customer-info-before.png) | [After](ui/customer-info/customer-info-1024.png) | [After](ui/customer-info/customer-info-1366.png) |

Captures show the Swing content area. Before captures show the refactored screens before this theme update. Checks use isolated fixtures containing 30 rooms and 24 guests. The 1024 × 768 checks use native windows. Windows caps the larger window on this display, so the 1366 × 768 captures render the same Swing content off-screen at the corresponding content size.

Programmatic UI checks cover loading, duplicate submission prevention, refresh, empty results, database failure, retry and Back navigation. Room search also checks the bed-type and availability filters. Additional state captures are saved beside each screen's size comparisons. Real hotel data is not used.

## Check-in form

CheckIn uses AppTheme, ScreenLayout and FormPanel for its heading, labeled fields, scrollable form and footer actions. Add and Back remain visible when the window is resized. The existing validation, room selection and database methods are unchanged.

[Before the theme update](ui/check-in/check-in-before.png) · [1024 × 768](ui/check-in/check-in-1024.png) · [1366 × 768 layout](ui/check-in/check-in-1366.png)

The before capture shows the refactored form before this theme change. The 1024 × 768 check uses a native window. Windows caps the larger window, so the 1366 × 768 capture renders the same content off-screen. A smaller 700 × 500 window was also checked for scrolling and visible footer actions.

Programmatic checks use isolated SQLite fixtures and synthetic guests. They cover room loading, grouped gender choices, missing names, invalid deposits, disabled controls during saving, duplicate submission prevention, saved guest and room values, empty room lists, database failures, retry after a failed save, reopening after a failed load, stale room selections and Back navigation. All 271 Maven tests also pass.

State captures include [loading](ui/check-in/check-in-loading.png), [saving](ui/check-in/check-in-saving.png) and [a cleared stale selection](ui/check-in/check-in-conflict.png). Dialog captures show [validation](ui/check-in/check-in-validation.png), [no available rooms](ui/check-in/check-in-empty.png), [a database failure](ui/check-in/check-in-error-dialog.png), [a room conflict](ui/check-in/check-in-conflict-dialog.png) and [success](ui/check-in/check-in-success.png).
