package org.osgi.service.resolver.alloy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class VersionsTest {

	static final AlloyModel MODEL = new AlloyModel("versions");

	@AfterAll
	static void allCommandsCovered() {
		MODEL.assertAllCommandsCovered();
	}

	@Test
	void orderIsStrictTotal() {
		MODEL.assertHolds("orderIsStrictTotal");
	}

	@Test
	void exampleHasInstance() {
		MODEL.assertSatisfiable("example");
	}

	@Test
	void majorOutweighsMinorAndMicro() {
		MODEL.assertSnippetHolds("""
			check { all a, b : Version | a.major < b.major implies lt[a, b] } for 4 Version, 4 Int
			""");
	}

	@Test
	void minorOutweighsMicro() {
		MODEL.assertSnippetHolds("""
			check { all a, b : Version | a.major = b.major and a.minor < b.minor implies lt[a, b] } for 4 Version, 4 Int
			""");
	}

	@Test
	void defaultVersionIsSmallest() {
		MODEL.assertSnippetHolds("""
			check { all v : Version, z : zero | not lt[v, z] } for 4 Version, 4 Int
			""");
	}

	@Test
	void defaultVersionCanExist() {
		MODEL.assertSnippetSatisfiable("""
			run { some zero } for 3 Version, 4 Int
			""");
	}
}
