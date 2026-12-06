# Shared Swing theme

The screens share `Hotel.ui.AppTheme`, `ScreenLayout` and `FormPanel` to reuse styling, page structure and labeled fields.

## Layout conventions

Use a dark teal header, a light background and white tables. `AppTheme` defines the Dialog font, 20-point body text, 34-point titles, 24-pixel margins and 16-pixel gaps.

Keep scrollable content in the center and navigation in the footer. Associate labels with controls using `setLabelFor`, keep keyboard focus visible, and disable submit actions while saving. Run database work in the background and update Swing controls on the event dispatch thread.

## Shared components

- `AppTheme` supplies headings, buttons, table styling and image loading.
- `ScreenLayout` supplies the header, body and footer, plus `scrollForm` for scrollable content.
- `FormPanel.field` adds a labeled row and accepts Swing controls or existing AWT `Choice` controls.

```java
ScreenLayout page = new ScreenLayout("Rooms");
FormPanel form = new FormPanel();
form.field("Room number", new JTextField(18));
page.body.add(ScreenLayout.scrollForm(form));
page.footer.add(AppTheme.button("Save", true), BorderLayout.LINE_END);
```

Use primary buttons for the main action and secondary buttons for Back or Cancel. Use read-only table models and right-align amounts. Load images through `AppTheme.icon`.

## Screenshots

The captures show Swing content areas. Room, room-search, customer and check-in images labeled Before show the refactored screens before the theme update. Their 1366 × 768 layouts were rendered off-screen because the display limited native window sizes. Older captures precede the Moroccan demo labels.

| Screen | Before | Current | Larger layout |
| --- | --- | --- | --- |
| Department | [Before](ui/department/department-before.png) | [Current](ui/department/department-1024.png) | [1366 × 768](ui/department/department-1366.png) |
| Rooms | [Before](ui/room/room-before.png) | [Current](ui/room/room-1024.png) | [1366 × 768](ui/room/room-1366.png) |
| Room search | [Before](ui/room-search/room-search-before.png) | [Current](ui/room-search/room-search-1024.png) | [1366 × 768](ui/room-search/room-search-1366.png) |
| Customers | [Before](ui/customer-info/customer-info-before.png) | [Current](ui/customer-info/customer-info-1024.png) | [1366 × 768](ui/customer-info/customer-info-1366.png) |
| Check-in | [Before](ui/check-in/check-in-before.png) | [Current](ui/check-in/check-in-1024.png) | [1366 × 768](ui/check-in/check-in-1366.png) |
| Checkout | — | [Current](ui/check-out/check-out-1024.png) | — |
| Update check-in | — | [Current](ui/update-check-in/update-check-in-1024.png) | — |
| Room status | — | [Current](ui/room-status/room-status-1024.png) | — |
| Add room | — | [Current](ui/add-room/add-room-1024.png) | — |

Additional loading, validation, error and success captures are in the corresponding folders under [ui/](ui/).
