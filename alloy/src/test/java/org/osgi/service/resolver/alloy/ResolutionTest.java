package org.osgi.service.resolver.alloy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class ResolutionTest {

	static final AlloyModel	MODEL	= new AlloyModel("resolution");

	static final String		SCOPE	= "for 4 Wire, 3 Filter, 4 Dictionary, 3 Resource, 4 Capability, 3 Requirement, 4 Namespace, 6 Value, 3 Version, exactly 8 String, 3 Int";

	@AfterAll
	static void allCommandsCovered() {
		MODEL.assertAllCommandsCovered();
	}

	@Test
	void exampleHasInstance() {
		MODEL.assertSatisfiable("example");
	}

	@Test
	void resourceWithoutRequirementsResolves() {
		MODEL.assertSnippetSatisfiable("""
			run { some res : Resource | no requirementsOf[res] and valid[res, res] and no Wire } %s
			""".formatted(SCOPE));
	}

	@Test
	void unsatisfiableRequirementFailsResolve() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some res : Resource, r : requirementsOf[res] | no candidateSet[r] and valid[res, Resource] } %s
			""".formatted(SCOPE));
	}

	@Test
	void providerOfWireIsResolved() {
		MODEL.assertSnippetHolds("""
			check { all toResolve, resolved : set Resource | valid[toResolve, resolved] implies Wire.provider in resolved } %s
			""".formatted(SCOPE));
	}

	@Test
	void everyRequirementHasOneWire() {
		MODEL.assertSnippetHolds("""
			check { all toResolve, resolved : set Resource | valid[toResolve, resolved] implies
				all r : requirementsOf[resolved] | one w : Wire | w.requirement = r } %s
			""".formatted(SCOPE));
	}

	@Test
	void wiredCapabilitySatisfiesInWellFormedContext() {
		MODEL.assertSnippetHolds("""
			check { all toResolve, resolved : set Resource | (wellFormed and valid[toResolve, resolved]) implies
				all w : Wire | satisfies[w.capability, w.requirement] } %s
			""".formatted(SCOPE));
	}

	@Test
	void requirementCannotBeWiredTwice() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some toResolve, resolved : set Resource | valid[toResolve, resolved] and some disj a, b : Wire | a.requirement = b.requirement } %s
			""".formatted(SCOPE));
	}

	@Test
	void resolvedProviderMustItselfBeWired() {
		MODEL.assertSnippetSatisfiable("""
			run { some a, b : Resource | a != b and valid[a, a + b] and some w : Wire | w.requirer = a and w.provider = b } %s
			""".formatted(SCOPE));
	}
}
