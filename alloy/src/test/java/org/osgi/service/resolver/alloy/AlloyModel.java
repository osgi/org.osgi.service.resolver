package org.osgi.service.resolver.alloy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import edu.mit.csail.sdg.alloy4.A4Reporter;
import edu.mit.csail.sdg.ast.Command;
import edu.mit.csail.sdg.ast.Module;
import edu.mit.csail.sdg.parser.CompUtil;
import edu.mit.csail.sdg.translator.A4Options;
import edu.mit.csail.sdg.translator.A4Solution;
import edu.mit.csail.sdg.translator.TranslateAlloyToKodkod;
import kodkod.engine.satlab.SATFactory;

/**
 * An Alloy module from {@code src/main/alloy} that tests can run commands on.
 * <p>
 * Tests either run a named command of the module or append a snippet with an
 * additional anonymous {@code run} or {@code check} command, so the
 * expectation is visible in the test and not in the model.
 */
public class AlloyModel {

	private static final Path	MODEL_DIR	= Path.of("src/main/alloy");

	private final Path			file;
	private final String		source;
	private final Set<String>	covered		= new HashSet<>();

	public AlloyModel(String module) {
		this.file = MODEL_DIR.resolve(module + ".als").toAbsolutePath();
		try {
			this.source = Files.readString(file, StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new IllegalArgumentException("Cannot read " + file, e);
		}
	}

	/** A named {@code check} must not have a counterexample. */
	public void assertHolds(String command) {
		covered.add(command);
		assertFalse(execute(source, command).satisfiable(), "Counterexample found for check " + command);
	}

	/** A named {@code run} must have an instance. */
	public void assertSatisfiable(String command) {
		covered.add(command);
		assertTrue(execute(source, command).satisfiable(), "No instance found for run " + command);
	}

	/** A named {@code run} must have no instance. */
	public void assertUnsatisfiable(String command) {
		covered.add(command);
		assertFalse(execute(source, command).satisfiable(), "Instance found for run " + command);
	}

	/** The snippet, a single {@code check} command, must not have a counterexample. */
	public void assertSnippetHolds(String snippet) {
		assertFalse(executeSnippet(snippet).satisfiable(), "Counterexample found for " + snippet);
	}

	/** The snippet, a single {@code run} command, must have an instance. */
	public void assertSnippetSatisfiable(String snippet) {
		assertTrue(executeSnippet(snippet).satisfiable(), "No instance found for " + snippet);
	}

	/** The snippet, a single {@code run} command, must have no instance. */
	public void assertSnippetUnsatisfiable(String snippet) {
		assertFalse(executeSnippet(snippet).satisfiable(), "Unexpected instance found for " + snippet);
	}

	/** Fails if the model has named commands that no test has exercised. */
	public void assertAllCommandsCovered() {
		Set<String> all = new TreeSet<>();
		for (Command c : parse(source).getAllCommands()) {
			all.add(c.label);
		}
		all.removeAll(covered);
		assertEquals(Collections.emptySet(), all, "Commands of " + file.getFileName() + " not covered by a test");
	}

	private A4Solution executeSnippet(String snippet) {
		String text = source + System.lineSeparator() + snippet + System.lineSeparator();
		List<Command> commands = parse(text).getAllCommands();
		return execute(text, commands.get(commands.size() - 1).label);
	}

	private A4Solution execute(String text, String command) {
		Module world = parse(text);
		for (Command c : world.getAllCommands()) {
			if (c.label.equals(command)) {
				A4Options options = new A4Options();
				// pure Java solver, needs no native libraries
				options.solver = SATFactory.find("sat4j").orElseThrow();
				try {
					return TranslateAlloyToKodkod.execute_command(A4Reporter.NOP, world.getAllReachableSigs(), c,
						options);
				} catch (Exception e) {
					throw new IllegalStateException("Cannot execute " + command, e);
				}
			}
		}
		return fail("No command " + command + " in " + file.getFileName());
	}

	private Module parse(String text) {
		// the text replaces the file content (Alloy needs a mutable map), opened modules are read from disk
		return CompUtil.parseEverything_fromFile(A4Reporter.NOP, new HashMap<>(Map.of(file.toString(), text)), file.toString());
	}
}
