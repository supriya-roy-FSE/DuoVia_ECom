# Plan: Three Images and One MP4 per T-Shirt

## Goal

Every published T-shirt product must have exactly three product images and one MP4 video. The product detail gallery will let shoppers inspect all four media items while product cards continue to use a still image.

## Current state and constraints

- The catalog is a static JSON file at `public/data/image-catalog.json`; each product points to an asset folder.
- The UI loads a per-folder `manifest.json`. Its current contract contains an `images` array, and the detail page renders image thumbnails only.
- The current `TShirtProduct` model has image URLs but no video field.
- The catalog lists 12 products. The workspace currently has six image manifests, with examples containing one and seven images, and no MP4 assets were found under the public data assets. The content must be supplied and normalized before the requirement can be met for every product.
- There is no product-media upload/admin workflow in this path. This plan assumes assets remain versioned under the Angular public assets and are deployed with the application.

## Proposed media contract

Keep the existing folder-per-product approach and make the manifest explicit instead of inferring media from every file in a folder:

```json
{
  "images": ["image-1.jpg", "image-2.jpg", "image-3.jpg"],
  "video": "product.mp4"
}
```

Each product folder must contain those three referenced images and one referenced MP4. Use stable, consistent filenames; the manifest, not filename sorting, determines image order. Keep `image-1` as the primary/card image. Reject invalid paths, missing files, duplicate image names, non-MP4 video names, and any manifest that does not list exactly three images and one video. Do not publish a product with incomplete media.

## Implementation sequence

### 1. Inventory and prepare product assets

- Audit every product ID in `image-catalog.json` against its folder and current files.
- Obtain/create exactly three optimized still images and one MP4 per product; reconcile existing folders with too few or too many images.
- Normalize extensions and filenames, preserve a useful image order (primary, alternate view, detail), and create/update all 12 manifests.
- Keep the still-image payload appropriately compressed and use web-friendly MP4 encoding (H.264/AAC where audio is needed). Establish a per-video size/duration budget before bulk encoding.

### 2. Define and validate the typed catalog contract

- Extend `FolderImageManifest` with a required `video` filename and make the manifest parser validate exact counts and safe relative filenames.
- Add a video URL field to `TShirtProduct`, then map the validated manifest to three image URLs plus one video URL in `ProductService`.
- Make invalid/missing media visible during development and prevent that product from being presented as complete; avoid silently filling gaps with fallback images because that would violate the required media count.
- Keep the catalog's `mainImageUrl` and cart/wishlist/order `imageUrl` values tied to a still image, never the video URL.

### 3. Add video to the product-detail gallery

- Keep three image thumbnails and add one clearly marked video thumbnail/action.
- Let the main preview switch between an image and a native video player. Use `controls`, `preload="metadata"`, `playsinline`, and the first image as the poster; do not autoplay.
- Preserve accessible names/selection state for each media item and ensure image alt text remains meaningful.
- Keep listing cards, cart, wishlist, and checkout summaries image-based. Selecting the video in the detail gallery must not cause an MP4 URL to be stored as the order item's image.

### 4. Verify and release

- Add service tests for valid manifests and invalid counts, missing video, wrong extension, duplicate names, and unsafe paths.
- Add product-detail tests for selecting each image and the video, returning from video to an image, and retaining a still image in cart/wishlist payloads.
- Run the Angular test suite and production build; inspect all 12 product pages on desktop and mobile, including a slow network and a failed video request.
- Add a release check that every catalog product has exactly three valid image files and one valid MP4 before deployment.

## Acceptance criteria

1. Every published product resolves to exactly three distinct image URLs and one `.mp4` URL.
2. The detail gallery offers all four media items and switches correctly between images and video.
3. The video is user-controlled, inline-capable on mobile, and does not autoplay.
4. Product listing, cart, wishlist, order, and checkout image fields continue to use a still image.
5. Missing, malformed, or incomplete media is reported and the affected product is not represented as compliant.
6. All catalog products pass the media release check; automated tests and the production build pass.

## Scope decision to confirm before implementation

This plan assumes media is curated in the repository and updates ship with a frontend deployment. If store staff must add or replace media without a deployment, that is a separate requirement: add an authenticated admin upload flow and durable media storage/CDN instead of writing directly to the static asset folders.
