<p align="center">
  <img src=".github/assets/banner.png" alt="Unofficial MonSender, with Kitty peeking over the edge">
</p>

<br>

> [!WARNING]
> This is a prototype. It was vibecoded and **has not been extensively reviewed or polished**, so neither users nor developers reusing the code should expect a flawless app. **It mainly exists to demonstrate my idea for making downloading to monbooru easier on Android**.
>
> Support is minimal and best effort only.

<br><br><br>

An unofficial Android companion for [MonLoader](https://github.com/monbooru/monloader), inspired by [MonSender](https://github.com/monbooru/monsender). Copy a link in any app, swipe up on the prompt, and it lands in MonLoader's download queue, ready for [monbooru](https://github.com/monbooru/monbooru).

This project is not affiliated with monbooru and is not made or maintained by the monbooru maintainers.

> [!WARNING]
> These screenshots were taken in version 0.3.0 and may be out of date.

<table align="center">
  <tr>
    <td align="center"><img src=".github/assets/send-prompt.png" width="160" alt=""><br><sub><b>Send prompt</b><br>Copy a link, swipe up</sub></td>
    <td align="center"><img src=".github/assets/sent.png" width="160" alt=""><br><sub><b>Sent</b><br>Queued in MonLoader</sub></td>
    <td align="center"><img src=".github/assets/paused-swipe.png" width="160" alt=""><br><sub><b>Quick pause</b><br>Swipe down for 30 min</sub></td>
    <td align="center"><img src=".github/assets/detections.png" width="160" alt=""><br><sub><b>Detections</b><br>Live MonLoader job status</sub></td>
  </tr>
  <tr>
    <td align="center"><img src=".github/assets/entry-menu.png" width="160" alt=""><br><sub><b>Link actions</b><br>Send again, copy, open</sub></td>
    <td align="center"><img src=".github/assets/paused.png" width="160" alt=""><br><sub><b>Paused</b><br>Time left at a glance</sub></td>
    <td align="center"><img src=".github/assets/settings.png" width="160" alt=""><br><sub><b>Settings</b><br>Server, pairing, detection</sub></td>
    <td align="center"><img src=".github/assets/settings-more.png" width="160" alt=""><br><sub><b>More settings</b><br>Overlay, privacy, build info</sub></td>
  </tr>
</table>

Meet **Kitty**, who keeps you company while you collect. She blinks, scratches, licks her paws and meows when you pet her. Pet her a lot and she might come a little closer (=^･ω･^=)

## Install

1. Download the latest APK from [Releases](../../releases).
2. Open it on your phone and allow installing from your browser or file manager when asked.

Requires Android 8.0 or newer.

To get updates automatically, add `https://github.com/IkariDevGIT/UnofficialMonsenderAndroid` to [Obtainium](https://github.com/ImranR98/Obtainium).

## Setup

1. **Server:** enter your MonLoader address, e.g. `http://192.168.1.20:8456`.
2. **Pair:** tap Pair, then approve the request in MonLoader under Settings → Pairing.
3. **Copy detection:** under Link detection, tap Turn on and enable the app's accessibility service.

   On Android 13 and newer, Android may say the setting is restricted. Tap App info, then ⋮ → Allow restricted settings, and turn the service on again.

The quick settings tile and the share menu work without copy detection.

**Just looking around?** Enter `test` as the server address. The app then talks to a built-in pretend MonLoader, so you can pair, send and watch jobs finish without a server.

## Folders and send options

- **Pick a folder on the prompt.** The prompt shows where the link will land. Tap it to pick another gallery or folder: type a path and get suggestions, browse the folder tree, or make a new folder. The prompt won't close by itself while you pick.
- **Send options.** Hold the link on the prompt to also add extra tags or cap how many posts a search fetches. A normal swipe keeps the defaults.
- **Favorite folders.** Save the folders you use most and pick them with one tap.
- **Per-site and per-app folders.** Under Settings → Folders, give a website or an app its own folder, and links from it go there automatically. A folder picked on the prompt wins, then a website's, then an app's. With none, MonLoader's own settings decide.

Listing galleries and folders needs MonLoader 1.15.0 and monbooru 1.25.0 or newer. With older versions you can still type a folder path.

## Privacy

**No data collection, fully offline.** There are no analytics, no tracking, no crash reporting and no accounts. The app never contacts anything except the MonLoader server you enter yourself, and it only does that to send the links you choose to send.

**What "log" means here.** The *log* is the list on the Detections tab: the last 20 links you sent, with whether they arrived, plus actual errors. It's a convenience for you, stored only on your phone, and never uploaded or shared with anyone. Nothing is written to Android's system log either.

- **Only links, ever.** The app reads the clipboard only right after a copy, and only to look for a link. Anything that isn't a link is ignored on the spot and never stored anywhere. Clips marked as sensitive (passwords, one-time codes) aren't read at all, and neither is anything until you've entered a MonLoader address.
- **Only what you send is logged.** Close the prompt without sending and the link is forgotten. While a prompt is open the link stays in memory only.
- **Your filters decide what's logged.** Copies in apps you've filtered out are ignored before the clipboard is even read. Links from sites you ignore get no prompt and are never logged. By default every app is watched, along with every site MonLoader supports and direct image links.
- **Pausing means nothing is read.** Pause copy detection from the status card at the top of the Detections tab, or swipe the prompt down for a quick 30 minutes. While paused, Android doesn't even pass the app the signs of a copy, so the clipboard isn't touched at all. The pause carries on through app and phone restarts and ends by itself when its time is up. Sharing a link to the app and the quick settings tile still work, since you use those on purpose.
- **Don't log, just send.** Turn this on under Settings → Privacy and the app keeps no history at all: links are sent and forgotten, the Detections tab stays empty, and the existing log is deleted. Only your settings are kept.

## Troubleshooting

**Copy detection keeps turning itself off.** Some phones (Samsung, Xiaomi, Huawei, Oppo and others) stop background apps to save battery, which also switches off their accessibility service. Set the app's battery usage to Unrestricted in App info, and on Samsung add it to Never sleeping apps. See [dontkillmyapp.com](https://dontkillmyapp.com) for your phone.

## Planned

- **Outbox:** links wait on your phone and go out on your terms. Hold them until MonLoader is reachable and send them as soon as it is, collect a few and send them together, or send at times you schedule. Nothing gets lost when you're away from home.

## Contributing

Pull requests are welcome as long as you've reviewed them at least a bit.

## License

[0BSD](LICENSE). Bundled assets keep their own licenses: JetBrains Mono and Dela Gothic One under the [SIL Open Font License](app/src/main/assets/licenses), and Kitty's meow from [BigSoundBank](https://bigsoundbank.com) under CC0.
