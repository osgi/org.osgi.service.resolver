/**
 * Values of capability attributes.
 *
 * The type of an attribute value decides how it is compared, e.g. versions are
 * not compared as strings.
 * Only the types String and Version are modelled for now.
 *
 * Spec: https://osgi.github.io/osgi/core/framework.module.html#i3306043 (typed attributes)
 * Spec: https://osgi.github.io/osgi/core/framework.module.html#framework.module.filtersyntax (comparison rules)
 */
module values

open versions

abstract sig Value {}

/** A string, using the native Alloy String type. */
sig StringValue extends Value {
	string : one String
}

/** A version used as an attribute value. */
sig VersionValue extends Value {
	version : one Version
}

/** Like for versions, two value atoms never represent the same value. */
fact uniqueValues {
	all disj a, b : VersionValue | a.version != b.version
	all disj a, b : StringValue | a.string != b.string
}

/** Equality is only possible between values of the same type. */
pred equal[a, b : Value] {
	a = b
}

/**
 * Ordering is only possible between values of the same type.
 * Strings are intentionally unordered, see README.md.
 */
pred less[a, b : Value] {
	a in VersionValue and b in VersionValue
	lt[a.version, b.version]
}

pred lessOrEqual[a, b : Value] {
	equal[a, b] or less[a, b]
}

/** Values of different types never compare, neither equal nor ordered. */
check differentTypesNeverCompare {
	all s : StringValue, v : VersionValue |
		not equal[s, v] and not less[s, v] and not less[v, s]
} for 4 Value, 4 Version, exactly 4 String, 4 Int

/** Ordering of version values follows the ordering of versions. */
check versionValuesFollowVersions {
	all a, b : VersionValue | less[a, b] iff lt[a.version, b.version]
} for 4 Value, 4 Version, exactly 4 String, 4 Int

run example {
	some s : StringValue | s.string = "a" and some disj a, b : VersionValue | less[a, b]
} for 4 Value, 4 Version, exactly 4 String, 4 Int
