# NeroDeep Shimeji

NeroDeep Shimeji brings the characters of **Nero Deep** to your desktop, where they roam on their own. Roon is currently
the only character you can spawn. He climbs walls and ceilings and can grab your cursor to spin around it.

The project plans to include all 11 Nero Deep characters. Each will have distinct behaviors and habits that reflect
their personality, along with interactions they can perform with other characters when they share the desktop.

[Download from GitHub Releases](https://github.com/Redmonk3y06/NeroDeep-Shimeji/releases/latest). Under **Assets**, download
`Shimeji-ee_<version>.zip`, extract it into a fresh folder, and follow [How to Start](#how-to-start).

## How to Start

1. Install Java 25 or newer. On Windows, the extracted folder includes `Install-Java25.bat`, which installs Temurin using WinGet.
2. Open `Shimeji-ee.exe` on Windows, or run `java -jar Shimeji-ee.jar` from the extracted folder on Windows, macOS, or Linux (X11).
3. Select **Roon** in the image set chooser to spawn him. Right-click Roon for his actions or use the tray icon for app-wide controls.

## Advanced Configuration

All configuration files are located in the `conf` folders. In general, none of these should need to be touched.

The `logging.properties` file defines how logging errors is done.

The `actions.xml` file specifies the different actions Shimeji can do. When listing images, only include the file name.
More detail on this file will hopefully be added later.

The `behaviors.xml` file specifies when Shimeji performs each action. More detail on this file will hopefully be added
later.

The `settings.properties` file details which Shimeji are active as well as the windows with which they can interact.
These settings can be changed using the program itself.

Each type of Shimeji is configured through:

1. An image set. This is located in `img/[NAME]`. The image set must contain all image files specified in the actions
   file.
2. An actions file. Unless `img/[NAME]/conf/actions.xml` or `conf/[NAME]/actions.xml` exists, `conf/actions.xml` will
   be used.
3. A behaviors file. Unless `img/[NAME]/conf/behaviors.xml` or `conf/[NAME]/behaviors.xml` exists, `conf/behaviors.xml`
   will be used.

The Image Set Chooser remembers your selection in `conf/settings.properties`. To set a character's preview image, use
`PreviewImage` in the character's `conf/info.xml`. The chooser looks for `shime1.png` by default.

Editing an existing configuration is fairly straightforward, but writing a brand-new configuration file is very
time-consuming and requires a lot of trial and error. Hopefully someone will write a guide for it someday, but until
then, you'll have to look at the existing `conf` files to figure it out. Basically, for every behavior, there must be a
corresponding action. Actions and behaviors can be a sequence of other actions or behaviors.

The following actions must be present for the `actions.xml` to be valid:

* ChaseMouse
* Fall
* Dragged
* Thrown

The following behaviors must be present for the `behaviors.xml` to be valid:

* ChaseMouse
* Fall
* Dragged
* Thrown

The icon used for the system tray is `img/icon.png`.

## How to Quit

Right-click the tray icon of Shimeji-ee, and select "Dismiss All".

## How to Uninstall

Delete the unzipped folder.

## Building

Install JDK 25 or newer and Maven, then run `mvn clean verify` from the repository root.
The distributable ZIP is written to `target/Shimeji-ee_<version>.zip`.
On Windows, `./compile.ps1` is a PowerShell shortcut that skips tests.

Pushing a Git tag that matches the Maven version builds the ZIP and publishes it to GitHub Releases.

## Credits and Licensing

NeroDeep Shimeji builds on DalekCraft2's [Shimeji Desktop](https://github.com/DalekCraft2/Shimeji-Desktop), which updates
[Kilkakon's Shimeji-ee fork](https://kilkakon.com/shimeji/) to Java 25 and Maven. Yuki Yamada of Group Finity created the
original [Shimeji](https://web.archive.org/web/20160901003054/http://www.group-finity.com/Shimeji/). The bundled Roon
artwork is shared with the artist's permission.

Upstream cross-platform work includes [linux-shimeji](https://github.com/asdfman/linux-shimeji),
[shimeji4mac](https://github.com/nonowarn/shimeji4mac), and
[ShimejiEE-cross-platform](https://github.com/LavenderSnek/ShimejiEE-cross-platform).

Shimeji-ee source is licensed under the BSD license. The original Shimeji uses the zlib/libpng license.
See [LICENSE.txt](LICENSE.txt) for the original notices.

## Troubleshooting

For a tutorial on how to get Shimeji running, watch [this video](https://www.youtube.com/watch?v=S7fPCGh5xxo).

You can also watch the [FAQ](https://www.youtube.com/watch?v=A1y9C1Vbn6Q) if you encounter problems.

You can also join Kilkakon's [Discord server](https://discord.gg/dcJGAn3).

Shimeji-ee takes a LOT of time to start if you have a lot of image sets, so give it some time. Try moving all but one
image set from the `img` folder to the `img/unused` folder to see if you have a memory problem.

If the Shimeji-ee icon appears, but no Shimeji appear:

1. Make sure you have the newest version of Shimeji-ee.
2. Make sure you only have image set folders in your `img` directory.
3. Make sure you have Java 25 or newer on your system.
4. From the extracted folder, run `java -jar Shimeji-ee.jar` to see startup messages in the terminal.
5. Check `ShimejieeLog0.log` for errors. Report issues with this fork on
   [GitHub Issues](https://github.com/Redmonk3y06/NeroDeep-Shimeji/issues).
