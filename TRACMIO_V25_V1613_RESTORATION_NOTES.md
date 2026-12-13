# Tracmio v2.5 UI + v16.13 Feature Restoration

## Source of truth
- Original v2.5 UI: `recovered/Tracmio_v2.5_Original_UI.html`
- Existing v16.13 feature prototype: `Tracmio_Complete_App_v16.13.html`
- Product/feature detail: `TRACMIO_EMD_PRD_v16.13.md`
- Restoration audit: `TRACMIO_16_13_MISSING_FEATURES_AUDIT.md`
- UX/source blueprint: `TRACMIO_UI_UX_MASTER_SPEC.md`

## Findings
The v2.5 HTML has 23 visible page views and the original onboarding/welcome overlay, dashboard, Aurora Teal Liquid Glass cards, fixed five-slot dock, and original modal interactions.
The v16.13 HTML has newer feature runtime logic, a 24-item tool catalogue, transaction/account workflows, export/restore, theme studio, app lock, and security features.

## Deliverable
`Tracmio_v2.5_UI_v16.13_Feature_Hybrid.html` is a link hub to both intact prototypes. It preserves the historical v2.5 interface and the v16.13 feature-source prototype without merging incompatible script globals or localStorage state.

## Important limitation
This is not yet a fully unified single-page application. The two prototypes have different DOM ID sets, global JavaScript functions, routes and storage keys. Blind script concatenation would cause collisions and risk state loss. The next engineering phase must port v16-only screens/actions into v2.5 route/component structure, map state carefully, and test every financial workflow. The hybrid index is an honest handoff/selector, not a claim that all functionality is already merged.
