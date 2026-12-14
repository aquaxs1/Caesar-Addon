# MCEF Modern (in-game browser)

The standalone Caesar Client bundles MCEF Modern 0.3.3+mc1.21.11.jcef146.0.10 by DimasKama
(https://modrinth.com/project/mcef-modern, source: https://github.com/DimasKama/mcef-modern),
licensed under the GNU Lesser General Public License v2.1 (see LICENSE_mcef-modern inside the nested jar).
It contains JCEF (BSD license) and downloads the Chromium Embedded Framework binaries on first use.

Change made for Caesar: the `fabric-api` entry was removed from the `depends` block of its fabric.mod.json,
because Caesar bundles the Fabric API modules MCEF Modern uses. The code is unchanged. You can replace the
nested jar `META-INF/jars/mcef-modern-0.3.3-caesar.jar` with any compatible MCEF Modern build.
