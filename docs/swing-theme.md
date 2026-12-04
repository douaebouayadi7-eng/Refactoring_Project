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
