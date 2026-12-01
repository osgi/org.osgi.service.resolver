package org.osgi.service.resolver.alloy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class ResolveTest {

	static final AlloyModel	MODEL	= new AlloyModel("resolve");

	static final String		SCOPE	= "for 3 Filter, 4 Dictionary, 3 Resource, 3 Capability, 2 Requirement, 4 Namespace, 6 Value, 3 Version, exactly 8 String, 3 Int";

	@AfterAll
	static void allCommandsCovered() {
		MODEL.assertAllCommandsCovered();
	}

	@Test
	void exampleHasInstance() {
		MODEL.assertSatisfiable("example");
	}

	@Test
	void requirementWithoutCandidatesExists() {
		MODEL.assertSnippetSatisfiable("""
			run { some r : Requirement | no findProviders[r] } %s
			""".formatted(SCOPE));
	}

	@Test
	void orderIsPartOfTheInput() {
		MODEL.assertSnippetSatisfiable("""
			run { some r : Requirement, disj a, b : Capability |
				findProviders[r][0] = a and findProviders[r][1] = b
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void candidateListHasNoGaps() {
		MODEL.assertSnippetHolds("""
			check { all r : Requirement, i : Int | some findProviders[r][i] implies (i = 0 or some findProviders[r][minus[i, 1]]) } %s
			""".formatted(SCOPE));
	}

	@Test
	void candidatesCanContainDuplicates() {
		MODEL.assertSnippetSatisfiable("""
			run { some r : Requirement | findProviders[r][0] = findProviders[r][1] } %s
			""".formatted(SCOPE));
	}

	@Test
	void candidateSetIgnoresOrder() {
		MODEL.assertSnippetHolds("""
			check { all r : Requirement | candidateSet[r] = findProviders[r][Int] } %s
			""".formatted(SCOPE));
	}

	@Test
	void wellFormedRejectsCandidateThatDoesNotSatisfy() {
		MODEL.assertSnippetUnsatisfiable("""
			run { wellFormed and some r : Requirement, c : candidateSet[r] | not satisfies[c, r] } %s
			""".formatted(SCOPE));
	}

	@Test
	void notWellFormedContextExists() {
		MODEL.assertSnippetSatisfiable("""
			run { not wellFormed } %s
			""".formatted(SCOPE));
	}

	@Test
	void wellFormedContextWithCandidateExists() {
		MODEL.assertSnippetSatisfiable("""
			run { wellFormed and some r : Requirement | some candidateSet[r] } %s
			""".formatted(SCOPE));
	}

	@Test
	void wellFormedDoesNotRequireAllMatchingCapabilities() {
		MODEL.assertSnippetSatisfiable("""
			run { wellFormed and some r : Requirement, c : Capability | satisfies[c, r] and c not in candidateSet[r] } %s
			""".formatted(SCOPE));
	}

	@Test
	void candidateOfOtherNamespaceIsNotWellFormed() {
		MODEL.assertSnippetUnsatisfiable("""
			run { wellFormed and some r : Requirement, c : candidateSet[r] | c.namespace.name != r.namespace } %s
			""".formatted(SCOPE));
	}

	@Test
	void wellFormedAndCompleteMeansCandidatesAreExactlyTheSatisfying() {
		MODEL.assertSnippetHolds("""
			check { (wellFormed and complete) implies all r : Requirement | candidateSet[r] = { c : Capability | satisfies[c, r] } } %s
			""".formatted(SCOPE));
	}

	@Test
	void completeDemandsSatisfyingCapabilitiesAreCandidates() {
		MODEL.assertSnippetUnsatisfiable("""
			run { complete and some r : Requirement, c : Capability | satisfies[c, r] and c not in candidateSet[r] } %s
			""".formatted(SCOPE));
	}

	@Test
	void completeAllowsRequirementWithoutCandidatesIfNothingSatisfies() {
		MODEL.assertSnippetSatisfiable("""
			run { complete and some r : Requirement | no candidateSet[r] and no c : Capability | satisfies[c, r] } %s
			""".formatted(SCOPE));
	}
}
