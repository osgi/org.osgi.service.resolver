package org.osgi.service.resolver.alloy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class ValuesTest {

	static final AlloyModel MODEL = new AlloyModel("values");

	@AfterAll
	static void allCommandsCovered() {
		MODEL.assertAllCommandsCovered();
	}

	@Test
	void differentTypesNeverCompare() {
		MODEL.assertHolds("differentTypesNeverCompare");
	}

	@Test
	void versionValuesFollowVersions() {
		MODEL.assertHolds("versionValuesFollowVersions");
	}

	@Test
	void exampleHasInstance() {
		MODEL.assertSatisfiable("example");
	}

	@Test
	void distinctStringsAreNotEqual() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some disj a, b : StringValue | equal[a, b] } for 4 Value, 4 Version, exactly 4 String, 4 Int
			""");
	}

	@Test
	void stringsAreNotOrdered() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some a, b : StringValue | less[a, b] } for 4 Value, 4 Version, exactly 4 String, 4 Int
			""");
	}
}
