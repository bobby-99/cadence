# Accessibility notes

What is checked automatically (see `ContrastTest`):

- Text, secondary and hint text reach 4.5:1 on the page and card colours of all six themes; text and secondary text also on raised surfaces.
- Accent colours: the label on a filled button reaches 3:1 (Blue 3.7:1, large/bold text) and 4.5:1 (Amber, Green); the accent on pure black reaches 4.5:1.
- Custom accents pick near-black or white labels, whichever reads better (at least 4.25:1).

Done by hand in code:

- Round and icon-only controls are at least 48 dp: clear-search, delete-session, remove step, remove sound, tag delete, habit stepper and tick.
- Icon buttons, the task check circle, and the habit tick and stepper have spoken labels for TalkBack.

Known gaps (not yet changed):

- White on the default Blue button is 3.7:1; it passes for large or bold text only. A darker blue for fills would pass 4.5:1 but changes the look.
- The Blue accent as text on the Midnight theme is about 3.4:1.
- The accent as small text on the Light theme and the date/time chips were not measured.
- Screen-reader order, custom actions for swipe gestures, and large-font layouts have not been tested on a device.
