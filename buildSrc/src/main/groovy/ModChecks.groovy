import groovy.json.JsonSlurper
import org.gradle.api.GradleException

import java.util.regex.Pattern
import java.util.zip.ZipFile

class ModChecks {

	private static final Pattern ENUM_ENTRY = Pattern.compile(/(?m)^\s+(POTTED_[A-Z0-9_]+)\s*\(/)
	private static final Pattern TINT_REF = Pattern.compile(/NotEnoughPotsBlockType\.(POTTED_[A-Z0-9_]+)/)
	private static final Pattern PLACEHOLDER = Pattern.compile(/\$\{[A-Za-z0-9_.]+\}/)

	static Set<String> readEnumNames(File enumFile) {
		if (!enumFile.isFile()) {
			throw new GradleException("Missing block type enum: ${enumFile}")
		}
		def names = new LinkedHashSet<String>()
		def matcher = ENUM_ENTRY.matcher(enumFile.getText('UTF-8'))
		while (matcher.find()) {
			names.add(matcher.group(1).toLowerCase(Locale.ROOT))
		}
		if (names.isEmpty()) {
			throw new GradleException("No POTTED_* constants parsed from ${enumFile}")
		}
		return names
	}

	static void verifyLootTables(File enumFile, File resourcesDir, String lootSubdir = 'data/notenoughpots/loot_table/blocks') {
		def expected = readEnumNames(enumFile)
		def lootDir = new File(resourcesDir, lootSubdir)
		if (!lootDir.isDirectory()) {
			throw new GradleException("Missing loot table directory: ${lootDir}")
		}

		def actual = lootDir.listFiles()
				.findAll { it.isFile() && it.name.endsWith('.json') }
				.collect { it.name.substring(0, it.name.length() - 5) } as Set<String>

		def missing = (expected - actual).sort()
		def orphaned = (actual - expected).sort()
		def errors = []
		if (missing) {
			errors << "Missing loot tables (${missing.size()}): ${missing.join(', ')}"
		}
		if (orphaned) {
			errors << "Orphaned loot tables (${orphaned.size()}): ${orphaned.join(', ')}"
		}

		def slurper = new JsonSlurper()
		for (String name : expected.intersect(actual).sort()) {
			def file = new File(lootDir, "${name}.json")
			def json
			try {
				json = slurper.parse(file, 'UTF-8')
			} catch (Exception e) {
				errors << "Invalid JSON in ${file.name}: ${e.message}"
				continue
			}
			if (json?.type != 'minecraft:block') {
				errors << "${file.name}: expected type 'minecraft:block', got '${json?.type}'"
			}
			def pools = json?.pools
			if (!(pools instanceof List) || pools.size() != 2) {
				errors << "${file.name}: expected 2 loot pools (pot + plant), got ${pools instanceof List ? pools.size() : pools}"
				continue
			}
			def drops = pools.collect { pool ->
				def entries = pool?.entries
				(entries instanceof List && !entries.isEmpty()) ? entries[0]?.name : null
			}
			if (!drops.contains('minecraft:flower_pot')) {
				errors << "${file.name}: missing 'minecraft:flower_pot' drop pool (got ${drops})"
			}
			def otherDrops = drops.findAll { it != 'minecraft:flower_pot' }
			if (otherDrops.size() != 1 || !(otherDrops[0] instanceof String) || !otherDrops[0].contains(':')) {
				errors << "${file.name}: expected one plant item drop alongside flower_pot (got ${drops})"
			}
		}

		if (errors) {
			throw new GradleException("Loot table verification failed:\n - " + errors.join('\n - '))
		}
	}

	static void verifyBlockModels(File enumFile, File resourcesDir, File galleryJson, boolean usesShadeDirectionOverride = true) {
		def expected = readEnumNames(enumFile)
		def errors = []
		def slurper = new JsonSlurper()

		resourcesDir.eachFileRecurse { File f ->
			if (f.isFile() && f.name.endsWith('.json')) {
				try {
					slurper.parse(f, 'UTF-8')
				} catch (Exception e) {
					errors << "Invalid JSON in ${resourcesDir.toPath().relativize(f.toPath())}: ${e.message}"
				}
			}
		}

		def bsDir = new File(resourcesDir, 'assets/notenoughpots/blockstates')
		def modelsDir = new File(resourcesDir, 'assets/notenoughpots/models/block')
		def actualBs = bsDir.isDirectory()
				? bsDir.listFiles().findAll { it.isFile() && it.name.endsWith('.json') }
						.collect { it.name.substring(0, it.name.length() - 5) } as Set<String>
				: [] as Set<String>

		def missingBs = (expected - actualBs).sort()
		def orphanedBs = (actualBs - expected).sort()
		if (missingBs) {
			errors << "Missing blockstates (${missingBs.size()}): ${missingBs.join(', ')}"
		}
		if (orphanedBs) {
			errors << "Orphaned blockstates (${orphanedBs.size()}): ${orphanedBs.join(', ')}"
		}

		for (String name : expected.intersect(actualBs).sort()) {
			def bsFile = new File(bsDir, "${name}.json")
			try {
				def bs = slurper.parse(bsFile, 'UTF-8')
				def plain = bs?.variants?.'""' ?: bs?.variants?.get('')
				def entry = (plain instanceof List) ? plain[0] : plain
				def modelRef = entry?.model
				if (!(modelRef instanceof String) || !modelRef.startsWith('notenoughpots:block/')) {
					errors << "blockstates/${name}.json: missing notenoughpots:block/... model reference"
					continue
				}
				def modelRel = modelRef.substring('notenoughpots:block/'.length())
				if (!new File(modelsDir, "${modelRel}.json").isFile()) {
					errors << "blockstates/${name}.json: references missing model '${modelRef}'"
				}
			} catch (Exception ignored) {
			}
		}

		if (modelsDir.isDirectory()) {
			modelsDir.listFiles().findAll { it.isFile() && it.name.endsWith('.json') }.sort { it.name }.each { File f ->
				try {
					def model = slurper.parse(f, 'UTF-8')
					def parent = model?.parent
					if (parent instanceof String && parent.startsWith('notenoughpots:block/')) {
						def parentRel = parent.substring('notenoughpots:block/'.length())
						if (!new File(modelsDir, "${parentRel}.json").isFile()) {
							errors << "models/block/${f.name}: parent '${parent}' does not exist"
						}
					}
					if (model?.elements instanceof List) {
						model.elements.eachWithIndex { el, idx ->
							if (el instanceof Map) {
								if (usesShadeDirectionOverride && el.containsKey('shade')) {
									errors << "models/block/${f.name} element[${idx}]: uses removed 'shade' key (use 'shade_direction_override' on 26.3+)"
								}
								if (!usesShadeDirectionOverride && el.containsKey('shade_direction_override')) {
									errors << "models/block/${f.name} element[${idx}]: uses 26.3+ 'shade_direction_override' key on pre-26.3 branch"
								}
							}
						}
					}
				} catch (Exception ignored) {
				}
			}
		}

		if (galleryJson != null && galleryJson.isFile()) {
			def gallery = slurper.parse(galleryJson, 'UTF-8')
			def plainNames = expected.collect { it.startsWith('potted_') ? it.substring('potted_'.length()) : it } as Set<String>
			def allKnown = expected + plainNames
			(gallery?.tints as Map)?.keySet()?.each { key ->
				if (!allKnown.contains(key)) {
					errors << "gallery.json tints: unknown variant '${key}'"
				}
			}
			(gallery?.added_in as Map)?.each { ver, list ->
				(list as List)?.each { key ->
					if (!allKnown.contains(key)) {
						errors << "gallery.json added_in['${ver}']: unknown variant '${key}'"
					}
				}
			}
		}

		if (errors) {
			throw new GradleException("Block model/asset verification failed:\n - " + errors.join('\n - '))
		}
	}

	static void verifyClientTints(File rootDir) {
		def clients = [
			fabric  : new File(rootDir, 'fabric/src/main/java/net/anweisen/notenoughpots/client/NotEnoughPotsFabricClient.java'),
			neoforge: new File(rootDir, 'neoforge/src/main/java/net/anweisen/notenoughpots/client/NotEnoughPotsNeoForgeClient.java'),
			forge   : new File(rootDir, 'forge/src/main/java/net/anweisen/notenoughpots/client/NotEnoughPotsForgeClient.java'),
		]
		def perLoader = [:]
		clients.each { loader, file ->
			if (!file.isFile()) return
			def code = file.readLines('UTF-8')
					.collect { it.replaceAll('//.*$', '') }
					.join('\n')
			def refs = new LinkedHashSet<String>()
			def m = TINT_REF.matcher(code)
			while (m.find()) {
				refs.add(m.group(1))
			}
			perLoader[loader] = refs
		}
		if (perLoader.size() < 2) return

		def allTinted = perLoader.values().flatten() as Set<String>
		def errors = []
		perLoader.each { loader, refs ->
			def missing = (allTinted - refs).sort()
			if (missing) {
				errors << "${loader} client is missing tint registrations present in other loaders: ${missing.join(', ')}"
			}
		}
		if (errors) {
			throw new GradleException("Cross-loader tint parity check failed:\n - " + errors.join('\n - '))
		}
	}

	static void verifyReleaseJar(File jarFile, File enumFile, String lootSubdir = 'data/notenoughpots/loot_table/blocks') {
		if (!jarFile.isFile()) {
			throw new GradleException("Built jar not found: ${jarFile}")
		}
		def expected = readEnumNames(enumFile)
		def errors = []
		def slurper = new JsonSlurper()

		new ZipFile(jarFile).withCloseable { ZipFile zip ->
			for (String requiredClass : [
				'net/anweisen/notenoughpots/NotEnoughPotsBlockType.class',
				'net/anweisen/notenoughpots/IPottedBlockType.class',
				'net/anweisen/notenoughpots/NotEnoughPotsCommons.class',
			]) {
				if (zip.getEntry(requiredClass) == null) {
					errors << "Missing bundled common class: ${requiredClass}"
				}
			}

			for (String metaPath : ['fabric.mod.json', 'META-INF/neoforge.mods.toml', 'META-INF/mods.toml', 'pack.mcmeta']) {
				def entry = zip.getEntry(metaPath)
				if (entry == null) continue
				def text = zip.getInputStream(entry).getText('UTF-8')
				def m = PLACEHOLDER.matcher(text)
				while (m.find()) {
					errors << "${metaPath} contains unexpanded placeholder '${m.group()}'"
				}
				if (metaPath.endsWith('.json') || metaPath == 'pack.mcmeta') {
					try {
						slurper.parseText(text)
					} catch (Exception e) {
						errors << "${metaPath} is not valid JSON: ${e.message}"
					}
				}
			}

			def missingLoot = expected.findAll { zip.getEntry("${lootSubdir}/${it}.json") == null }
			if (missingLoot) {
				errors << "Jar is missing ${missingLoot.size()} loot tables: ${missingLoot.take(5).join(', ')}"
			}
			def missingBs = expected.findAll { zip.getEntry("assets/notenoughpots/blockstates/${it}.json") == null }
			if (missingBs) {
				errors << "Jar is missing ${missingBs.size()} blockstates: ${missingBs.take(5).join(', ')}"
			}
		}

		if (errors) {
			throw new GradleException("Jar verification failed for ${jarFile.name}:\n - " + errors.join('\n - '))
		}
	}

}
