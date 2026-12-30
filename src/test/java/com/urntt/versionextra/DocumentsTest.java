package com.urntt.versionextra;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Checks that the links in the documents lead somewhere. */
class DocumentsTest {
	private static final List<String> DOCUMENTS = Arrays.asList("README.md", "CHANGELOG.md", "AGENTS.md", "docs/behavior.md");
	private static final Pattern HEADING = Pattern.compile("#{1,6} (.+)");
	private static final Pattern LINK = Pattern.compile("\\[([^\\]]*)]\\(([^)\\s]+)\\)");
	/** What GitHub leaves out of a heading's anchor. */
	private static final Pattern NOT_IN_ANCHORS = Pattern.compile("[^\\p{L}\\p{N}_\\- ]");

	@Test
	void linksLeadToFilesAndHeadings() throws IOException {
		List<String> broken = new ArrayList<>();
		for (String name : DOCUMENTS) {
			Path document = Paths.get(name);
			Matcher link = LINK.matcher(String.join("\n", read(document)));
			while (link.find()) {
				String target = link.group(2);
				if (!target.contains("://") && !leadsSomewhere(document, target)) {
					broken.add(name + ": " + link.group());
				}
			}
		}
		assertEquals(Collections.emptyList(), broken, "links that lead nowhere");
	}

	private static boolean leadsSomewhere(final Path document, final String target) throws IOException {
		int hash = target.indexOf('#');
		String file = hash < 0 ? target : target.substring(0, hash);
		Path path = file.isEmpty() ? document : document.resolveSibling(file);
		return Files.exists(path) && (hash < 0 || anchors(path).contains(target.substring(hash + 1)));
	}

	private static Set<String> anchors(final Path document) throws IOException {
		Set<String> anchors = new HashSet<>();
		Map<String, Integer> uses = new HashMap<>();
		boolean isCode = false;
		for (String line : read(document)) {
			if (line.startsWith("```")) {
				isCode = !isCode;
			}
			Matcher heading = HEADING.matcher(line);
			if (!isCode && heading.matches()) {
				String anchor = anchor(heading.group(1));
				int use = uses.merge(anchor, 1, Integer::sum);
				anchors.add(use == 1 ? anchor : anchor + "-" + (use - 1));
			}
		}
		return anchors;
	}

	/** The anchor that GitHub gives a heading. */
	private static String anchor(final String heading) {
		String text = LINK.matcher(heading).replaceAll("$1").toLowerCase(Locale.ROOT);
		return NOT_IN_ANCHORS.matcher(text).replaceAll("").replace(' ', '-');
	}

	private static List<String> read(final Path document) throws IOException {
		return Files.readAllLines(document, StandardCharsets.UTF_8);
	}
}
