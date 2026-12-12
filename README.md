# Wolf3DBB

Experimental Java ME reimplementation of id Software's Wolfenstein 3D for BlackBerry OS 6.0 and Curve 9300 (320×240). The download contains only code. It does not embed the levels, sprites, sounds, palette or other game files.

## Set up game data

- Copy your legally obtained Wolfenstein 3D 1.4 shareware files into Device Memory/Wolf3DBB/wl1/ (or use the same folder on the SD card). For registered data use Wolf3DBB/wl6/. Use lowercase filenames. The app loads VSWAP, VGAGRAPH, VGAHEAD, VGADICT, MAPHEAD and GAMEMAPS for the selected edition.
- Obtain GAMEPAL.OBJ separately from the [original source tree](https://github.com/id-Software/wolf3d/blob/master/WOLFSRC/OBJ/GAMEPAL.OBJ). Run `python tools/extract_palette.py GAMEPAL.OBJ palette.vga` on your computer and put palette.vga with your game data. For a browser download, use GitHub's Raw download so the file is not HTML.
- Keep Wolf3D.jar and Wolf3D.jad together. A preverified JAR/JAD and a BBOS 6 COD are included. On-device operation of this updated build has not been verified.

W/S move, A/D turn, Q/E strafe, hold R to run, Enter or trackpad click fires, Space uses, 1–4 switches weapons, M/Esc opens the menu. This port has no sound playback. Quick load restores player state; enemies and doors reset.

## Build

Use JDK 8 and the BlackBerry JDE 6.0 SDK. Run `powershell -File build.ps1 -Sdk "C:\\path\\to\\JDE6"`. Installer files are written to a new build folder. No game files are needed to compile.

The Java implementation references the classic DOS source. id Software originally released that source under a limited license, then [relicensed the engine under the GPL](https://github.com/id-Software/Wolf3D-iOS/blob/master/wolf3d/readme_iWolf.txt). See COPYING. Original game data is separate and remains under its applicable terms. This project is unofficial.


## Verification

Desktop tests loaded and rendered all ten shareware maps from separate local files, rejected malformed palettes, and passed the door, ammo and exit probes. The asset-free JAR compiled and preverified with OS 6. These checks are not a handset or full playthrough test.
