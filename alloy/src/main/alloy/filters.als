/**
 * Filters on the attributes of capabilities.
 *
 * Spec: https://osgi.github.io/osgi/core/framework.module.html#framework.module.filtersyntax
 *
 * A filter is generic: it matches a dictionary of typed values, like
 * Filter.matches(Map) which respects the case of the keys. What the dictionary
 * stands for (e.g. the attributes of a capability) is not a concern of this module.
 *
 * Filter values are typed (see values.als): converting the string of a filter
 * into the type of the compared attribute is a concern of whoever builds the
 * filter, not of the model.
 */
module filters

open values

/**
 * A map from names to values, the input of a filter.
 * Dictionaries with the same entries are the same dictionary.
 * A name has at most one value, a missing name is not present.
 */
sig Dictionary {
	entries : String -> lone Value
}

fact uniqueDictionaries {
	all disj a, b : Dictionary | a.entries != b.entries
}

/** A filter is a tree of operators and comparisons, it matches a set of dictionaries. */
abstract sig Filter {
	matches : set Dictionary
}

/** A filter combining other filters, the grammar requires at least one operand. */
abstract sig Composite extends Filter {
	operands : some Filter
}

/** All operands must match. */
sig And extends Composite {}

/** At least one operand must match. */
sig Or extends Composite {}

/** Matches if the operand does not match. */
sig Not extends Filter {
	operand : one Filter
}

/** A filter that looks at a single attribute. */
abstract sig Comparison extends Filter {
	attribute : one String
}

/** {@code (attr=*)}: the capability has the attribute. */
sig Present extends Comparison {}

/** A comparison of the attribute with a value. */
abstract sig Compare extends Comparison {
	value : one Value
}

/** {@code (attr=value)} */
sig Equal extends Compare {}

/** {@code (attr>=value)}: the attribute is greater or equal to the value. */
sig GreaterEq extends Compare {}

/** {@code (attr<=value)}: the attribute is less or equal to the value. */
sig LessEq extends Compare {}

/** A filter is a finite tree. */
fact acyclic {
	no f : Filter | f in f.^(operands + operand)
}

/** The attribute names the filter compares, in any of its comparisons. */
fun names[f : Filter] : set String {
	(f.*(operands + operand) & Comparison).attribute
}

/**
 * The value of an attribute, none if the dictionary does not have the attribute.
 * A comparison with a missing attribute is false.
 */
fun value[d : Dictionary, f : Comparison] : lone Value {
	d.entries[f.attribute]
}

fact semantics {
	all f : And, d : Dictionary | d in f.matches iff all g : f.operands | d in g.matches
	all f : Or, d : Dictionary | d in f.matches iff some g : f.operands | d in g.matches
	all f : Not, d : Dictionary | d in f.matches iff d not in f.operand.matches
	all f : Present, d : Dictionary | d in f.matches iff some value[d, f]
	all f : Equal, d : Dictionary | d in f.matches iff some v : value[d, f] | equal[v, f.value]
	all f : GreaterEq, d : Dictionary | d in f.matches iff some v : value[d, f] | lessOrEqual[f.value, v]
	all f : LessEq, d : Dictionary | d in f.matches iff some v : value[d, f] | lessOrEqual[v, f.value]
}

run example {
	some f : And, d : Dictionary | d in f.matches and some f.operands
} for 4 Filter, 3 Dictionary, 4 Value, 3 Version, exactly 3 String, 3 Int
