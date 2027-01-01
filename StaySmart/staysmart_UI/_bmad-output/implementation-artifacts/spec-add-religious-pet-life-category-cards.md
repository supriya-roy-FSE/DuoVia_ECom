---
title: 'Add Religious, Pet, and Life Category Cards'
type: 'feature'
created: '2027-01-02'
status: 'done'
route: 'dispatch'
review_loop_iteration: 0
baseline_commit: 'c9c398443f4da1f5a4488d820197af1cefd87444'
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** The storefront categories are backed by a fixed local catalog. New products require manual catalog changes, and the home page does not offer Religious, Pet, and Life categories.

**Approach:** Make all six category cards open a live collection backed by a Google Drive folder whose name matches the card. The backend lists image files in each configured folder and exposes each as a product. Newly added images appear on the next fetch without a frontend catalog edit. Serve private images through a backend proxy; keep Drive credentials server-side. Use each image filename as the product name, Drive file ID as its stable ID, and default price ₹599 with sizes S, M, L, XL, XXL.

**Drive folders:** Men `1mN9dXMXpXYHI6EUovRIy5uo7n0P0hKi1`; Women `19VknIGS22EgNCwLUNCZf0B98Q23oxFHq`; Kids `1L2D0yn-BsjFwDtkiwECYxH5_eGddz6TH`; Religious `1E4Zts78xdcljQ2-wrJC3mTKm50VJZjmJ`; Pet `1NBlyuTAxPhms3yqni41wS4sPca4wVXla`; Life `1gSUWEDVMlIe7v2-OxC3KWQq46pW3wwxK`. All are shared with backend service account as Viewer.

</frozen-after-approval>

## Code Map

- `src/app/components/home/home.component.ts` and `.html` — define/render category cards and route to `/products/:category`; extend to six categories and load representative imagery from each collection.
- `src/app/services/product.service.ts` — currently merges static `public/data/image-catalog.json` into fixed `men`/`women`/`kids` buckets. Replace/extend this path to request dynamic products from the backend per category.
- `src/app/models/tshirt.model.ts` — product and order category types currently admit only `men`/`women`/`kids`; assess and extend types consistently.
- `src/app/components/product-listing/product-listing.component.ts` — validates route categories and displays collection labels; currently redirects unknown categories home.
- `staysmart_backend/src/main/java/com/staysmart/stay_smart/storage/GoogleDriveImageService.java` — initializes Drive API using backend credentials and currently uploads feedback images; extend with safe folder listing and image metadata reads.
- `staysmart_backend/src/main/java/com/staysmart/stay_smart/storage/GoogleSheetsProperties.java` and `src/main/resources/application.properties` — hold Drive configuration. Add per-category folder IDs using environment-backed properties; never expose credentials to Angular.
- `staysmart_backend/src/main/java/com/staysmart/stay_smart/controller/AdminDataController.java` — existing `/api` controller; add a public read-only category products endpoint or a dedicated controller.
- UI/backend worktree contains unrelated changes and build artifacts; preserve these and limit edits to required feature source/config.

## Tasks & Acceptance

**Execution:**
- [x] Add configurable folder IDs for all six exact category names; validate folder access and only serve supported image MIME types.
- [x] Add a backend endpoint that lists current image files from the selected folder and returns stable Drive file IDs, product names, image URLs, and confirmed default metadata; keep credentials server-side and proxy image bytes through validated backend routes.
- [x] Update storefront models, category cards, routes, and collection loading so every folder image is one product and newly added files appear on the next fetch.
- [x] Add backend and frontend tests for category validation, image-only filtering, empty folders, access errors, and newly appearing products.

**Acceptance Criteria:**
- Given the home page is open and a Drive category folder contains images, when the category section loads, then all six cards use imagery fetched from their matching folders and retain the responsive card layout.
- Given a category folder contains image files, when its collection is fetched, then each supported image is represented as one product with stable identity and a usable image URL.
- Given another image is added to a configured folder, when the collection is fetched again, then the new image appears without a frontend catalog edit.
- Given a folder contains non-image files or is empty, when its collection loads, then non-image files are omitted and an empty/error state appears without breaking other categories.
- Given a configured folder ID points to a folder whose name differs from its category, when the collection is requested, then the backend rejects the mismatched configuration.
- Given an unsupported category or inaccessible folder is requested, when the API responds, then it handles the request safely without exposing credentials or disrupting other categories.

## Implementation Notes

- Keep category folder IDs externalized in environment-backed backend configuration and proxy image bytes so Drive files need not be public.
- New products use the confirmed default price ₹599 and sizes S, M, L, XL, XXL unless metadata support is added later.
- Verification: `mvnw.cmd test` passed (16 tests); `npm test -- --watch=false` passed (14 tests); and the Angular production build passed with existing bundle/component stylesheet budget warnings. No live Google Drive request was performed; folder sharing is user-confirmed, while deployed credentials, folder IDs, and exact folder display names remain unverified at runtime.

## Review Triage Log

- patch — Frontend product names exposed filename extensions and asserted unverified fabric specifications. Removed extensions from shopper-facing names and replaced fabricated specifications with a neutral availability message; ProductService tests pass.
- patch — Collection order was labeled “Newest” without a timestamp, and the empty-folder view offered a no-op clear-search button. Renamed the option and show Clear Search only for active queries.
- patch — Empty new-category cards had no valid local preview. Added a designed placeholder for collections without fetched images.
- patch — Same-category concurrent fetches and delayed product-detail responses could apply stale results. Added latest-request guards and route-parameter checks, with a service race regression test.
- patch — Product list endpoint response mapping and image-proxy stream lacked controller-level tests. Added response contract, error mapping, and stream tests.
- patch — Unsupported TIFF images and empty/oversized files could be listed or served inconsistently. Excluded TIFF and filtered zero/oversized files; streamed image data and bounded transfer size, covered by service tests.
- false — The claim that Drive sharing was represented as runtime-verified is disproved: the frozen intent explicitly records the user's confirmation, and the implementation note now distinguishes it from the still-unverified runtime configuration.
- false — The claim that the task was complete despite a failing Angular suite no longer applies: the launch-time-dependent test was made deterministic and the full suite passes (14 tests).
- defer — A planning artifact in the dirty worktree still describes the pre-feature static catalog; it is separate existing planning content, not required to implement this feature.
- defer — Root `.gitignore` rules and generated Angular/Maven artifacts were already present in the dirty worktree and are not part of this feature's source changes; preserve them rather than altering unrelated user state.
- defer — The maintenance-mode default and its backend default-specific test are unrelated pre-existing configuration work; the current frontend suite passes, but the deployment default is not newly verified here.

