# Finally, Your Khmer Keyboard Gets It
> *You already type Khmer in English letters. Your keyboard should probably figure that out.*

Let's be honest. When you text your friends, you probably don't open a Khmer keyboard and spend the next five minutes hunting for the right consonant and its subscript.

You type `ot dg te` and call it a day.

This fork of [FlorisBoard](https://github.com/florisboard/florisboard) takes that habit and does something useful with it. Type Khmer the way you normally do, using Latin letters, and it converts your text into actual Khmer script as you type.

Think Pinyin, except nobody agreed on the romanization rules.

```text
you type:    knhom jong tov phsar
you get:     ខ្ញុំចង់ទៅផ្សារ
```

**No standardized romanization to memorize.** People write Khmer differently in Latin letters. Is it `knhom`, `nh`, or `khnhom`? Depends on the person, the conversation, and possibly how much sleep they got. The model was trained on real-world romanized Khmer rather than a rigid transliteration standard, so you can type more naturally.

**English words can stay English.** `ot mean wifi te` → អត់មាន wifi ទេ.

It handles mixed Khmer-English input too. Apparently, years of people inventing their own romanization conventions have finally amounted to something useful.
## How it works

- **Type a phrase.** Your Latin input stays underlined while you type. The candidate bar shows its Khmer conversion.
- **Keep typing.** Spaces continue the current phrase instead of immediately committing it.
- **Commit when ready.** Tap the Khmer candidate or press Enter to insert it. No unnecessary spaces between Khmer words.
- **Changed your mind?** The original Latin input is available as a candidate too. Your questionable spelling choices remain your own.
- **Runs locally.** The conversion model runs on your phone through ONNX Runtime. No server is involved in the inference process. The model itself is roughly 7 MiB.

A small privacy note: a keyboard can see practically everything you type. That's already a pretty uncomfortable amount of access. There's no reason to send your typing to another server just to convert it into Khmer.

ONNX Runtime ships with telemetry, so it's switched off in code, its startup hook is removed, and the internet permission it sneaks in is removed too. The app has no network access at all, same as upstream FlorisBoard. A keyboard sees everything you type; it has no business phoning home.

## Where the interesting bits live

Curious about how this works? The Khmer implementation lives in:

- `ime/nlp/khmer/` - Kotlin implementation of the conversion pipeline.
- `assets/khmer/` - Model and associated assets.

The model is [Samdei Type Mini](https://huggingface.co/samdei/samdei-type-mini), and the decoder is a Kotlin port of [the original Samdei Type implementation](https://github.com/Samdei-Labs/samdei-type).

## Try it

This is a personal fork, so you'll have to build it yourself. Civilization has not reached the point where everything comes with a convenient installer.

1. Check out the `khmer` branch.
2. Build the debug APK:

   ```bash
   ./gradlew assembleDebug
   ```

3. Install the resulting APK.
4. Enable FlorisBoard in Android's keyboard settings.
5. Open FlorisBoard's **Languages & Layouts**, tap **+**, and select **Khmer (Cambodia)**.
6. Open a chat and type:

   ```text
   sok sabay te
   ```

   You should get:

   ```text
   សុខសប្បាយទេ
   ```

Congratulations. You can now type Khmer the way you've probably been typing it for years.

## The fine print

A few things worth knowing before anyone gets too excited:

- **Personal project.** This is an independent fork of FlorisBoard. It is not affiliated with or endorsed by the original project. Please don't send upstream maintainers bug reports about changes made here.
- **Based on an older version.** This fork uses the `v0.6.0-alpha02` tag because upstream `main` is undergoing a substantial rewrite of its input code. Rebasing onto that mid-rewrite would be a fun way to waste a weekend.
- **AI-slop.** The Khmer implementation was developed with help from an AI agent. FlorisBoard's [AI policy](AI_POLICY.md) does not permit AI-written contributions upstream, so this work stays in its own fork.

This is a side project, not a replacement for every Khmer input method. It works well enough to be useful, and that's a decent place to start.

## The questionable existence of this thing is made possible by

I didn't invent much here. I just found several excellent projects, made them talk to each other, and hoped Android wouldn't complain.

These people deserve the actual credit:
- **[Samdei Type Mini](https://huggingface.co/samdei/samdei-type-mini)** by **Samdei Labs**.
  The model doing the heavy lifting: converting romanized Khmer into Khmer script. Used as-is, without modifying the model. The inference decoder is a Kotlin port of their reference implementation.
  Special credit to **Mengsay Loem** and the Samdei Type contributors for making this possible. [Release article](https://huggingface.co/blog/mengsay/samdei-type) · [Technical report](https://github.com/Samdei-Labs/samdei-type/blob/main/paper/samdei-type.pdf).
  Apache-2.0.

- **[FlorisBoard](https://github.com/florisboard/florisboard)** by Patrick Goldinger and [the FlorisBoard contributors](https://github.com/florisboard/florisboard/graphs/contributors).
  The keyboard itself. Without it, I'd probably be writing an Android keyboard from scratch, which sounds like a terrible use of my remaining lifespan and token.
  Apache-2.0.

- **[ONNX Runtime](https://github.com/microsoft/onnxruntime)** by Microsoft.
  For running the model locally on Android. Because making a keyboard depend on a remote server would be a particularly stupid design decision.
  MIT.

Full credits, licenses, and citations are in [CREDITS.md](CREDITS.md).

---

*Everything below this line is the original FlorisBoard README. It is kept here for upstream project information and has not been rewritten.*

<img align="left" width="80" height="80"
src=".github/repo_icon.png" alt="App icon">

# FlorisBoard [![Crowdin](https://badges.crowdin.net/florisboard/localized.svg)](https://crowdin.florisboard.org) [![Matrix badge](https://img.shields.io/badge/chat-%23florisboard%3amatrix.org-blue)](https://matrix.to/#/#florisboard:matrix.org) [![Contributor Covenant](https://img.shields.io/badge/Contributor%20Covenant-2.1-4baaaa.svg)](CODE_OF_CONDUCT.md) [![FlorisBoard CI](https://github.com/florisboard/florisboard/actions/workflows/android.yml/badge.svg?event=push)](https://github.com/florisboard/florisboard/actions/workflows/android.yml)

**FlorisBoard** is a free and open-source keyboard for Android 8.0+
devices. It aims at being modern, user-friendly and customizable while
fully respecting your privacy. Currently in beta state.

<table>
<tr>
<th align="center" width="50%">
<h3>Stable <a href="https://github.com/florisboard/florisboard/releases/latest"><img alt="Latest stable release" src="https://img.shields.io/github/v/release/florisboard/florisboard?sort=semver&display_name=tag&color=28a745"></a></h3>
</th>
<th align="center" width="50%">
<h3>Preview <a href="https://github.com/florisboard/florisboard/releases"><img alt="Latest preview release" src="https://img.shields.io/github/v/release/florisboard/florisboard?include_prereleases&sort=semver&display_name=tag&color=fd7e14"></a></h3>
</th>
</tr>
<tr>
<td valign="top">
<p><i>Major versions only</i><br><br>Updates are more polished, new features are matured and tested through to ensure a stable experience.</p>
</td>
<td valign="top">
<p><i>Major + Alpha/Beta/Rc versions</i><br><br>Updates contain new features that may not be fully matured yet and bugs are more likely to occur. Allows you to give early feedback.</p>
</td>
</tr>
<tr>
<td valign="top">
<p>
<a href="https://apt.izzysoft.de/fdroid/index/apk/dev.patrickgold.florisboard"><img src="https://gitlab.com/IzzyOnDroid/repo/-/raw/master/assets/IzzyOnDroid.png" height="64" alt="IzzySoft repo badge"></a>
<a href="https://f-droid.org/packages/dev.patrickgold.florisboard"><img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" height="64" alt="F-Droid badge"></a>
</p>
<p>

**Google Play**: Join the [FlorisBoard Test Group](https://groups.google.com/g/florisboard-closed-beta-test), then visit the [testing page](https://play.google.com/apps/testing/dev.patrickgold.florisboard). Once joined and installed, updates will be delivered like for any other app. ([Store entry](https://play.google.com/store/apps/details?id=dev.patrickgold.florisboard))

</p>
<p>

**Obtainium**: [Auto-import stable config][obtainium_stable]

</p>
<p>

**Manual**: Download and install the APK from the release page.

</p>
</td>
<td valign="top">
<p><a href="https://apt.izzysoft.de/fdroid/index/apk/dev.patrickgold.florisboard.beta"><img src="https://gitlab.com/IzzyOnDroid/repo/-/raw/master/assets/IzzyOnDroid.png" height="64" alt="IzzySoft repo badge"></a></p>
<p>

**Google Play**: Join the [FlorisBoard Test Group](https://groups.google.com/g/florisboard-closed-beta-test), then visit the [preview testing page](https://play.google.com/apps/testing/dev.patrickgold.florisboard.beta). Once joined and installed, updates will be delivered like for any other app. ([Store entry](https://play.google.com/store/apps/details?id=dev.patrickgold.florisboard.beta))

</p>
<p>

**Obtainium**: [Auto-import preview config][obtainium_preview]

</p>
<p>

**Manual**: Download and install the APK from the release page.

</p>
</td>
</tr>
</table>

Beginning with v0.7 FlorisBoard will enter the public beta on Google Play.

## Highlighted features
- Integrated clipboard manager / history
- Advanced theming support and customization
- Integrated extension support (still evolving)
- Emoji keyboard / history / suggestions

> [!IMPORTANT]
> Word suggestions/spell checking are not included in the current releases
> and are a major goal for the v0.6 milestone.

Feature roadmap: See [ROADMAP.md](ROADMAP.md)

## Contributing
Want to contribute to FlorisBoard? That's great to hear! There are lots of
different ways to help out, please see the [contribution guidelines](CONTRIBUTING.md) for more info.

## Addons Store
The official [Addons Store](https://beta.addons.florisboard.org) offers the possibility for the community to share and download FlorisBoard extensions.
Instructions on how to publish addons can be found [here](https://github.com/florisboard/florisboard/wiki/How-to-publish-on-FlorisBoard-Addons).

Many thanks to Ali ([@4H1R](https://github.com/4H1R)) for implementing the store!

> [!NOTE]
> During the initial beta release phase, the Addons Store _will_ only accept theme extensions.
> Later on we plan to add support for language packs and keyboard extensions.

## List of permissions FlorisBoard requests
Please refer to this [page](https://github.com/florisboard/florisboard/wiki/List-of-permissions-FlorisBoard-requests)
to get more information on this topic.

## APK signing certificate hashes

The package names and SHA-256 hashes of the signature certificate are listed below, so you can verify both FlorisBoard variants with apksigner by using `apksigner verify --print-certs florisboard-<version>-<track>.apk` when you download the APK.
If you have [AppVerifier](https://github.com/soupslurpr/AppVerifier) installed, you can alternatively copy both the package name and the hash of the corresponding track and share them to AppVerifier.

##### Stable track:

dev.patrickgold.florisboard<br>
0B:80:71:64:50:8E:AF:EB:1F:BB:81:5B:E7:A2:3C:77:FE:68:9D:94:B1:43:75:C9:9B:DA:A9:B6:57:7F:D6:D6

##### Preview track:

dev.patrickgold.florisboard.beta<br>
0B:80:71:64:50:8E:AF:EB:1F:BB:81:5B:E7:A2:3C:77:FE:68:9D:94:B1:43:75:C9:9B:DA:A9:B6:57:7F:D6:D6


## Used libraries, components and icons
* [AndroidX libraries](https://github.com/androidx/androidx) by
  [Android Jetpack](https://github.com/androidx)
* [AboutLibraries](https://github.com/mikepenz/AboutLibraries) by
  [mikepenz](https://github.com/mikepenz)
* [Google Material icons](https://github.com/google/material-design-icons) by
  [Google](https://github.com/google)
* [JetPref preference library](https://github.com/patrickgold/jetpref) by
  [patrickgold](https://github.com/patrickgold)
* [KotlinX coroutines library](https://github.com/Kotlin/kotlinx.coroutines) by
  [Kotlin](https://github.com/Kotlin)
* [KotlinX serialization library](https://github.com/Kotlin/kotlinx.serialization) by
  [Kotlin](https://github.com/Kotlin)
* [ONNX Runtime](https://github.com/microsoft/onnxruntime) by
  [Microsoft](https://github.com/microsoft) (added in this fork)
* [Samdei Type Mini](https://huggingface.co/samdei/samdei-type-mini) model by
  Mengsay Loem and The Samdei Type Authors (added in this fork)

Many thanks to [Nikolay Anzarov](https://www.behance.net/nikolayanzarov) ([@BloodRaven0](https://github.com/BloodRaven0)) for designing and providing the main app icons to this project!

## License
```
Copyright 2020-2026 The FlorisBoard Contributors

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

Thanks to [The FlorisBoard Contributors](https://github.com/florisboard/florisboard/graphs/contributors) for making this project possible!

<!-- BEGIN SECTION: obtainium_links -->
<!-- auto-generated link templates, do NOT edit by hand -->
<!-- see fastlane/update-readme.sh -->
[obtainium_preview]: https://apps.obtainium.imranr.dev/redirect.html?r=obtainium://app/%7B%22id%22%3A%22dev.patrickgold.florisboard.beta%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fflorisboard%2Fflorisboard%22%2C%22author%22%3A%22florisboard%22%2C%22name%22%3A%22FlorisBoard%20Preview%22%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Atrue%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22preview%5C%22%7D%22%7D%0A
[obtainium_stable]: https://apps.obtainium.imranr.dev/redirect.html?r=obtainium://app/%7B%22id%22%3A%22dev.patrickgold.florisboard%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fflorisboard%2Fflorisboard%22%2C%22author%22%3A%22florisboard%22%2C%22name%22%3A%22FlorisBoard%20Stable%22%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Afalse%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22stable%5C%22%7D%22%7D%0A
<!-- END SECTION: obtainium_links -->
