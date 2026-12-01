/**
 * Versions (without qualifier).
 *
 * Spec: https://osgi.github.io/osgi/core/framework.module.html#i2655136
 */
module versions

/**
 * A version consists of three non-negative numbers.
 * The qualifier is omitted on purpose, see README.md.
 */
sig Version {
	major : one Int,
	minor : one Int,
	micro : one Int
}

/** Version numbers are non-negative, the grammar only permits digits. */
fact nonNegative {
	all v : Version | v.major >= 0 and v.minor >= 0 and v.micro >= 0
}

/** Two versions with equal parts are the same version, so atoms are never duplicates. */
fact unique {
	all disj a, b : Version | a.major != b.major or a.minor != b.minor or a.micro != b.micro
}

/**
 * Natural ordering: major, then minor, then micro.
 * Spec: https://osgi.github.io/osgi/core/framework.api.html#org.osgi.framework.Version (compareTo)
 */
pred lt[a, b : Version] {
	a.major < b.major
	or (a.major = b.major and a.minor < b.minor)
	or (a.major = b.major and a.minor = b.minor and a.micro < b.micro)
}

pred lte[a, b : Version] {
	a = b or lt[a, b]
}

/** The default version 0.0.0, if it exists in the scope. */
fun zero : set Version {
	{ v : Version | v.major = 0 and v.minor = 0 and v.micro = 0 }
}

/** Sanity check: lt is irreflexive, transitive and total on distinct versions. */
check orderIsStrictTotal {
	(all a : Version | not lt[a, a])
	and (all a, b, c : Version | lt[a, b] and lt[b, c] implies lt[a, c])
	and (all disj a, b : Version | lt[a, b] or lt[b, a])
} for 5 Version, 4 Int

/** Instance showing versions differing in each part. */
run example {
	some disj a, b, c : Version |
		a.major != b.major and a.minor != c.minor
} for 4 Version, 4 Int
