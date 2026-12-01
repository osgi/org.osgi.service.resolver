package org.osgi.service.resolver.alloy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class FiltersTest {

	static final AlloyModel	MODEL	= new AlloyModel("filters");

	static final String		SCOPE	= "for 5 Filter, 3 Dictionary, 6 Value, 3 Version, exactly 3 String, 3 Int";

	@AfterAll
	static void allCommandsCovered() {
		MODEL.assertAllCommandsCovered();
	}

	@Test
	void exampleHasInstance() {
		MODEL.assertSatisfiable("example");
	}

	@Test
	void filterCannotContainItself() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some f : Not | f.operand = f } %s
			""".formatted(SCOPE));
	}

	@Test
	void missingAttributeNeverMatchesComparison() {
		MODEL.assertSnippetHolds("""
			check { all f : Comparison, c : Dictionary |
				no c.entries[f.attribute] implies c not in f.matches
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void negatedComparisonOnMissingAttributeMatches() {
		MODEL.assertSnippetSatisfiable("""
			run { some f : Not, c : Dictionary |
				f.operand in Comparison and no c.entries[f.operand.attribute] and c in f.matches
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void presentMatchesAnyValue() {
		MODEL.assertSnippetHolds("""
			check { all f : Present, c : Dictionary | c in f.matches iff f.attribute in c.entries.Value } %s
			""".formatted(SCOPE));
	}

	@Test
	void valueOfOtherTypeNeverMatches() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some f : Compare, c : Dictionary, v : c.entries[f.attribute] |
				c in f.matches and ((v in StringValue and f.value in VersionValue)
					or (v in VersionValue and f.value in StringValue))
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void stringsOnlyMatchWhenEqual() {
		MODEL.assertSnippetHolds("""
			check { all f : GreaterEq + LessEq, c : Dictionary |
				(f.value in StringValue and c in f.matches) implies c.entries[f.attribute] = f.value
			} %s
			""".formatted(SCOPE));
	}

	/** (&(version>=a)(!(version>=b))) is the version range [a,b). */
	@Test
	void versionRangeIsAFilter() {
		MODEL.assertSnippetHolds("""
			check { all f : And, g : GreaterEq, n : Not, h : GreaterEq, c : Dictionary, v : VersionValue |
				(f.operands = g + n and n.operand = h and g.attribute = "version" and h.attribute = "version"
					and g.value in VersionValue and h.value in VersionValue and c.entries["version"] = v)
				implies (c in f.matches iff (lte[g.value.version, v.version] and lt[v.version, h.value.version]))
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void versionRangeFilterCanMatchAndMiss() {
		MODEL.assertSnippetSatisfiable("""
			run { some f : And, g : GreaterEq, n : Not, h : GreaterEq, disj c, d : Dictionary |
				f.operands = g + n and n.operand = h and g.attribute = "version" and h.attribute = "version"
				and g.value in VersionValue and h.value in VersionValue
				and c in f.matches and d.entries["version"] in VersionValue and d not in f.matches
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void notIsTheComplement() {
		MODEL.assertSnippetHolds("""
			check { all f : Not, c : Dictionary | c in f.matches iff c not in f.operand.matches } %s
			""".formatted(SCOPE));
	}

	@Test
	void orMatchesWhenAnyOperandMatches() {
		MODEL.assertSnippetHolds("""
			check { all f : Or, c : Dictionary | c in f.matches implies some g : f.operands | c in g.matches } %s
			""".formatted(SCOPE));
	}

	@Test
	void dictionariesWithSameEntriesAreTheSame() {
		MODEL.assertSnippetHolds("""
			check { all a, b : Dictionary | a.entries = b.entries implies a = b } %s
			""".formatted(SCOPE));
	}
}
