# Orvio · DESIGN REFINEMENT

## Direction

The [public Claude product overview](https://claude.com/product/overview) uses distinct display and reading styles, short grouped sections and generous space. [Anthropic’s public design guidance](https://github.com/anthropics/skills/blob/main/skills/brand-guidelines/SKILL.md) illustrates the effect of warm neutrals, contrast and limited accents. Orvio keeps its name, icon and native messenger controls. The design pairs a warm ink header and copper actions with pale or charcoal reading surfaces. Android serif is for short display text. Conversation and control text uses the existing sans-serif and emoji fallback. No third-party assets, fonts or runtime libraries were added.

| Role | Classic | Night Blue |
| --- | --- | --- |
| Canvas / surface | #F2EEE6 / #FFFCF6 | #1B1A18 / #262421 |
| Body / secondary | #28251F / #665F55 | #F7F1E7 / #BFB6A8 |
| Action / error | #914326 / #9E3032 | #FFB590 / #FFA7A2 |
| Sent bubble / text | #F5DECC / #392417 | #523526 / #FFF2E5 |

| Shared metrics | Values |
| --- | --- |
| Type | Display 30, setup heading 32sp, title 18, composer 17, body 16, metadata 14, caption 13. Canvas row scaling is bounded by the available line box. |
| Layout | 16dp side margin, 20dp inset, 12dp gap, 48dp avatar, 24dp icon, 48dp action target, 40dp non-interactive section label. |
| Shape | 12dp setup fields, 15dp client fields, 16dp action corners. Bubble inset 10dp and group gap 4dp. |
| Motion | Navigation 238/196ms, sheet 224/184ms, panel 210ms, short fade 112ms. Honor reduced motion. Request high frame rate during supported scrolling only. |

## Review inventory

| Screen family | Implementation and limits |
| --- | --- |
| Setup, introduction, phone, OTP, 2FA, recovery | Scrollable API entry with separate link and labels, protected hash and errors. Six-page native pager, compact login text and inputs. Never screenshot the secure setup or real login. |
| Drawer, account switcher, chat list, archive, folders, calls, search | Shared avatar and text columns, rebalanced badges and metadata, bottom tabs with existing position preference and filter logic. Synthetic search-style rows exercise multiple scripts. |
| Conversation, selection, replies, media, input | Group spacing, bubble geometry, quote rule, timestamps, composer, keyboard panel, attachment transitions. Reactions, rich text, albums, playback, polls, forwards and service content inherit existing rendering and semantic colors. |
| Contacts, profiles, groups, channels, members, settings and nested pages | Common headers, row layout, icons, switches, section labels, descriptions and dividers. Notifications, storage, permission and Telegram privacy pages use these shared primitives. |
| Empty, loading, offline, error, overlays, confirmations | Network and status text, empty states, progress ring, popup options, native dialogs, action notices. Existing state machines and confirmation actions remain in place. |

Coverage through shared views does not establish visual acceptance of each account-specific state. Runtime evidence and unresolved device checks are tracked in [PROGRESS.md](PROGRESS.md). The target frame budget at 120 Hz is 8.33 ms. Software rendering with ARM translation cannot establish physical Redmi performance.
