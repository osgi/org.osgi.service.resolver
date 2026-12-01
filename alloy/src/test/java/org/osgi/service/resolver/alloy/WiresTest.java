package org.osgi.service.resolver.alloy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class WiresTest {

	static final AlloyModel	MODEL	= new AlloyModel("wires");

	static final String		SCOPE	= "for 3 Wire, 3 Filter, 4 Dictionary, 3 Resource, 3 Capability, 3 Requirement, 4 Namespace, 6 Value, 3 Version, exactly 8 String, 3 Int";

	@AfterAll
	static void allCommandsCovered() {
		MODEL.assertAllCommandsCovered();
	}

	@Test
	void exampleHasInstance() {
		MODEL.assertSatisfiable("example");
	}

	@Test
	void wireLinksToTheDeclaringResources() {
		MODEL.assertSnippetHolds("""
			check { all w : Wire | w.requirer = declaringResource[w.requirement] and w.provider = declaringResource[w.capability] } %s
			""".formatted(SCOPE));
	}

	@Test
	void sameConnectionIsOneWire() {
		MODEL.assertSnippetHolds("""
			check { all a, b : Wire | a.requirement = b.requirement and a.capability = b.capability implies a = b } %s
			""".formatted(SCOPE));
	}

	@Test
	void requirementCanBeWiredToSeveralCapabilities() {
		MODEL.assertSnippetSatisfiable("""
			run { some disj a, b : Wire | a.requirement = b.requirement } %s
			""".formatted(SCOPE));
	}

	@Test
	void resourceCanBeWiredToItself() {
		MODEL.assertSnippetSatisfiable("""
			run { some w : Wire | w.requirer = w.provider } %s
			""".formatted(SCOPE));
	}

	@Test
	void wireToNonCandidateExists() {
		MODEL.assertSnippetSatisfiable("""
			run { some w : Wire | w.capability not in candidateSet[w.requirement] } %s
			""".formatted(SCOPE));
	}

	@Test
	void wiresFromCandidatesInWellFormedContextSatisfy() {
		MODEL.assertSnippetHolds("""
			check { (wellFormed and fromCandidates) implies all w : Wire | satisfies[w.capability, w.requirement] } %s
			""".formatted(SCOPE));
	}
}
