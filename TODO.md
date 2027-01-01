# Follow-up roadmap
- Physical-device and emulator test of actual WebView page, PDF/DOCX import, keyboard events, select/radio, encrypted storage and on-device uploads. Browser tests emulate the same JS engine but cannot certify the Android OS experience.
- Test the ordinary encrypted export/import on a physical handset. Owner-configured persistent signing secrets and sensitive-field-specific migration remain separate tasks; no prior app signer is recoverable.
- Test the optional desktop active-tab extension with actual Chrome/Edge toolbar activation on varied ATS pages. No remote personal-data storage.
- Add richer structured resume review (multiple job entries and education history) and optional user-selected attachments.
- Add tested ATS-specific custom widgets, and a private user-controlled metadata-only correction export, without storing raw application answers, credentials, PII or third-party page contents.
- Keep protected/unknown question review and manual submit/CAPTCHA policy. Never automate legal attestations or add anti-bot bypass.

- Verify Android tab switching, user-gesture popups, import/restore dialogs, screenshot/Gemini overlay, and actual data updater on a physical handset. Current unit tests cover generation guard, data permissions/hash, portable backup and private-pack safety; browser tests cover real field events and outline.

## Next
- [ ] Physical Android verification: approve a real applicant site, edit ordinary work answers, navigate multi-step forms, confirm green save feedback, try a second approved site, and restore an encrypted backup.
- [ ] Improve support for employer-specific custom widgets while preserving explicit labels, same-origin protection and user review.
- [ ] Owner-provisioned persistent signing key for in-place APK updates.
