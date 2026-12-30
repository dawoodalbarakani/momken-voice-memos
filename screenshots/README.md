# Apple Voice Memos — visual reference set

This folder tracks the public Apple Voice Memos App Store reference material used for UX analysis.

## Source
- App Store listing: https://apps.apple.com/us/app/voice-memos/id1069512134
- Third-party screenshot index: https://apps.appfollow.io/ios/voice-memos/1069512134?country=na

## Asset acquisition status
The App Store page exposes six screenshot carousel entries in its rendered page, but the page reader does not expose their original image URLs or binary data. The third-party index exposes four direct Apple CDN image URLs. The current repository integration can create text Git objects, but the available GitHub file API does not upload binary image bytes, and the connected browser session is unavailable in this run.

Accordingly, **no screenshot image files are represented as downloaded**. The URLs below are source references only. Do not treat this folder as containing the complete Apple screenshot set.

## Direct screenshot source URLs exposed by the index

1. Apple Watch screenshot 5  
   https://is1-ssl.mzstatic.com/image/thumb/PurpleSource221/v4/7c/b3/67/7cb36761-044f-7ce8-9be2-9f43c84c954f/5._VoiceMemos_410x502_U200a_iWatchOS26.png/410x502.png
2. Apple Watch screenshot 4  
   https://is1-ssl.mzstatic.com/image/thumb/PurpleSource221/v4/77/60/96/776096aa-986b-5f09-d7eb-3c246322c0c3/4._VoiceMemos_410x502_U200a_iWatchOS26.png/410x502.png
3. Apple Watch screenshot 2  
   https://is1-ssl.mzstatic.com/image/thumb/PurpleSource211/v4/6c/7c/bc/6c7cbcb1-e6fd-3890-caea-795b38f5ecec/2._VoiceMemos_410x502_U200a_iWatchOS26.png/410x502.png
4. Apple Watch screenshot 3  
   https://is1-ssl.mzstatic.com/image/thumb/PurpleSource221/v4/c3/ad/91/c3ad9145-ee7d-9963-279b-c3e9d7807111/3._VoiceMemos_410x502_iWatchOS26.png/410x502.png

## Use
These are reference materials for design analysis only. Rebuild the interaction model with native Jetpack Compose and Material 3; do not copy Apple's logos, icons, proprietary artwork, or exact screenshot compositions. Preserve Momken branding, Arabic-first localization, RTL/LTR, accessibility, and Android platform conventions.

See [ux-style-guide.md](ux-style-guide.md) for the implementation direction.
