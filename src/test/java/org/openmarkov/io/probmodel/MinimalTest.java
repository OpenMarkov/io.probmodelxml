package org.openmarkov.io.probmodel;

import static org.junit.Assert.*;

import java.io.FileNotFoundException;
import java.util.List;

import org.junit.Test;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;

public class MinimalTest {

	private final String realNetwork = "BN-asia";
	private final String notExistingNetwork = "not-exists-network";
	
	@Test(expected=FileNotFoundException.class)
	public void testLoadNotExistingProbNet() throws FileNotFoundException {
		Util util = new Util();
		try {
			util.getProbNet(notExistingNetwork);
		} catch (ParserException e) {
			// Unreachable code
			fail("Network does not exists.");
		}
	}
	
	private final int expectedNumVariablesBNAsia = 8;
	
	@Test
	public void testLoadRealProbNet() throws FileNotFoundException, ParserException, NonProjectablePotentialException, WrongCriterionException {
		Util util = new Util();
		ProbNet probNet = util.getProbNet(realNetwork);
		assertNotNull(realNetwork);
		assertEquals(expectedNumVariablesBNAsia, probNet.getVariables().size());
		List<Potential> potentials = probNet.getPotentials();
		assertEquals(expectedNumVariablesBNAsia, potentials.size());
		for (Potential potential : potentials) {
			TablePotential tablePotential = potential.getCPT();
			boolean allZeros = true;
			for (int i = 0; allZeros && i < tablePotential.values.length; i++) {
				allZeros &= tablePotential.values[i] == 0.0; 
			}
			assertFalse(allZeros); // A typical reading error assings zero to each value in a TablePotential
		}
	}

}
