# Apple Voice Memos — reference material

This folder tracks the public Apple Voice Memos App Store reference material and UX research used for Momken Voice Memos.

## Sources
- [Apple Voice Memos App Store listing](https://apps.apple.com/us/app/voice-memos/id1069512134)
- [Apple iPhone User Guide — Voice Memos (iOS 27)](https://support.apple.com/guide/iphone/play-it-back-iphebbd067ce/27/ios/27)
- [Complete feature audit and Android parity mapping](../docs/voice-memos-user-guide-parity.md)
- [UX style guide](ux-style-guide.md)

## Asset acquisition status
The App Store page exposes six screenshot carousel entries in its rendered page, but the page reader did not expose their original image URLs or binary data. A third-party index exposed four direct Apple CDN image URLs. Those are source references only.

**No screenshot image files are represented as downloaded.** Do not treat this folder as containing the complete Apple screenshot set. The user-guide audit is based on Apple’s written feature documentation, not on a complete visual audit of all current iPhone screenshots.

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
These references inform interaction analysis only. Rebuild behavior with native Jetpack Compose and Material 3; do not copy Apple logos, icons, proprietary artwork, or exact screenshot compositions. Preserve Momken branding, Arabic-first localization, RTL/LTR, accessibility, and Android platform conventions.
