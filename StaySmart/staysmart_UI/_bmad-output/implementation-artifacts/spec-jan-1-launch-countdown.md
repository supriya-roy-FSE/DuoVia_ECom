---
title: 'Jan 1 Launch Countdown Page'
type: 'feature'
created: '2026-12-27'
status: 'done'
route: 'oneshot'
review_loop_iteration: 1
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Visitors need a clear, polished indication that the DuoVia Styles storefront is preparing to launch, rather than encountering an unfinished site.

**Approach:** Present a responsive, branded pre-launch page with a live countdown to January 1, 2027 at 12:00 AM Asia/Kolkata. When the countdown reaches zero, automatically reveal the existing storefront.

</frozen-after-approval>

## Implementation Notes

- Added a full-screen responsive DuoVia Styles countdown shell in the existing navy-and-amber palette; the public storefront is revealed when the countdown reaches zero, while `/admin` remains accessible.
- Countdown target is January 1, 2027 at 12:00 AM Asia/Kolkata. Timer initialization waits until the browser's first render to keep SSR hydration deterministic.
- Updated the app shell and added a standalone countdown component with arithmetic, expiration, and route-access tests; removed the obsolete starter-app title assertion. A polite live region announces the storefront opening without reading the timer each second.
- Review follow-up: the countdown asset remains base-href-relative, and `src/index.html` sets `<base href="/DuoVia_ECom/">`, so nested Angular routes still resolve it from the deployment root. Reminder/signup/social links are deferred until official contact destinations are supplied.
- Production build succeeds. It reports the existing 500 kB initial-bundle budget warning and existing Home/Product Detail component CSS budget warnings.

## Review Triage Log

- false — Relative logo asset resolution is governed by the app's `/DuoVia_ECom/` base href in `src/index.html`, so it resolves under the deployment root on nested routes.
- addressed — Added specific product value (limited-edition tees, vivid prints, comfortable everyday fits), a polite launch announcement, and tests for expiry and public/admin route behavior.
- defer — A reminder or social CTA needs official signup/social URLs; inventing destinations would mislead visitors.
