# Demo assets plan

Goal: a recruiter understands the product in 10 seconds from the README.

## Shipped now
- `docs/assets/demo.svg` — static mock of the panel advising on a
  `javax.persistence` import with a copy-paste fix. Embed in README.

## GIF storyboard (record on Windows, 1280x720, <=15s, <=5MB)
1. IDE with `examples/legacy-demo` open; companion panel docked right.
2. Type `import javax.persistence.Entity;` — panel alerts (blocker card).
3. Click copy on `import jakarta.persistence.Entity;`, paste, error clears.
4. Run tests; panel celebrates the green build.
Record with ScreenToGif (free), 12 fps, crop to IDE+panel, export
`docs/assets/demo.gif`, replace the SVG in the README hero.

## Screenshots checklist
- [ ] Panel idle/watching state
- [ ] Blocker card with snippet + copy button
- [ ] Checklist with next step
- [ ] Honest-uncertainty card with "Check online"
Keep filenames `docs/assets/shot-<name>.png`, width 1200px, no personal
paths, usernames or real project code in frame.
