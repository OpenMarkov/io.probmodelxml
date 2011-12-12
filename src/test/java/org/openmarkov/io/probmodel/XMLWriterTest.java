/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.io.probmodel;

import static org.junit.Assert.*;

import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;

import org.junit.Test;

import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;

public class XMLWriterTest {

	@Test
	public void readWriteNetwork() {
		ProbNet trivialNetWrited = createTrivialNet();
		
		// Write test network
		PGMXWriter writer = PGMXWriter.getUniqueInstance();
		String testNetworkName = "test";
		try {
			writer.writeProbNet(testNetworkName, trivialNetWrited);
		} catch (WriterException e) {
			fail("Can not write network.");
		}
		
		// Read the preceding network
		PGMXReader reader = PGMXReader.getUniqueInstance();
		ProbNet trivialNetReaded = null;
		try {
			trivialNetReaded = reader.loadProbNet(testNetworkName);
		} catch (ParserException e) {
			fail("Can not read network:" + e.getLocalizedMessage ());
		}
		
		// Compare both networks
		compareNetworks(trivialNetWrited, trivialNetReaded);
	}
	
	@Test
	public void readHPVNetwork() { 
		String testFile = "HPV-model-0.1.0.pgmx";
		ProbNet probNet;
		try {
			URL url = this.getClass().getClassLoader().getResource(testFile);
			probNet = PGMXReader.getUniqueInstance().loadProbNet(url.getFile());
			assertNotNull(probNet);
			PGMXWriter.getUniqueInstance().
					writeProbNet("test-HPV-model-0.1.0.pgmx", probNet);
		} catch (ParserException e) {
			fail("Parser exception: " + e.getLocalizedMessage());
		} catch (WriterException e) {
			fail("Writer exception: " + e.getLocalizedMessage());
		}
	}
	
	/** Compares to probNets: number of nodes, variables, links and potentials. 
	 * @param probNet1. <code>ProbNet</code>
	 * @param probNet2. <code>ProbNet</code> */
	private void compareNetworks(ProbNet probNet1, ProbNet probNet2) {
		// Compare network type restrictions
		assertEquals(probNet1.getNetworkType(), probNet2.getNetworkType());
		// Compare constraints
		HashSet<PNConstraint> constraints1 = 
				new HashSet<PNConstraint>(probNet1.getConstraints());
		ArrayList<PNConstraint> constraints2 = probNet2.getConstraints();
		for (PNConstraint constraint : constraints2) {
			assertTrue(constraints1.contains(constraint));
		}
		// Compare variables
		// Number of nodes of each node type
		for (NodeType nodeType : NodeType.values()) {
			assertEquals(probNet1.getNumNodes(nodeType), 
					probNet2.getNumNodes(nodeType));
		}
		// Variables
		ArrayList<Variable> variables1 = probNet1.getVariables();
		for (Variable variable1 : variables1) {
			String variableName1 = variable1.getName();
			try {
				ProbNode probNode2 = probNet2.getProbNode(variableName1);
				ProbNode probNode1 = probNet1.getProbNode(variable1);
				Node node1 = probNode1.getNode();
				Node node2 = probNode2.getNode();
				// Checks that probNode1 and probNode2 has the same number of 
				// children, siblings and parents.
				assertEquals(node1.getNumChildren(), node2.getNumChildren());
				assertEquals(node1.getNumParents(), node2.getNumParents());
				assertEquals(node1.getNumSiblings(), node2.getNumSiblings());
				// Checks the variable name
				Variable variable2 = probNode2.getVariable();
				assertTrue(variableName1.contentEquals(variable2.getName()));
				// Check that the states are the same
				int numStates1 = variable1.getNumStates();
				assertEquals(numStates1, variable2.getNumStates());
				for (int i = 0; i < numStates1; i++) {
					assertTrue(variable1.getStateName(i).contentEquals(
							variable2.getStateName(i)));
				}
				// Check that the potentials are the same
				ArrayList<Potential> potentials1 = probNode1.getPotentials();
				ArrayList<Potential> potentials2 = probNode2.getPotentials();
				int numPotentials1 = potentials1.size();
				assertEquals(numPotentials1, potentials2.size());
				// Until now (24-11-2011) a node has 0 or 1 potentials
				if (numPotentials1 == 1) { 
					Potential potential10 = potentials1.get(0);
					Potential potential20 = potentials2.get(0);
					ArrayList<Variable> variables10 = 
							potential10.getVariables();
					ArrayList<Variable> variables20 = 
							potential20.getVariables();
					int numVariables10 = variables10.size();
					assertEquals(numVariables10, variables20.size());
					// Assumption: same variables are at the same position in 
					// both potentials.
					for (int i = 0; i < numVariables10; i++) {
						Variable variable10i = variables10.get(i);
						Variable variable20i = variables20.get(i);
						// TODO Terminar
					}
				}
			} catch (ProbNodeNotFoundException e) {
				fail("Node " + variableName1 + " not found.");
			}
		}
	}

	/** Auxiliary method for method writeReadNetwork.
	 * @return An influence diagram with two chance nodes (X and Y), one 
	 * decision (D) and one utility (U). Links: X->Y, Y->D, X->U and D->U.
	 * <code>ProbNet</code> */
	private ProbNet createTrivialNet() {
		ProbNet probNet = new ProbNet(InfluenceDiagramType.getUniqueInstance());

		// Variables
		Variable X = new Variable("A", 2);
		Variable Y = new Variable("B", 2); 
		Variable D = new Variable("D", 2);
		Variable U = new Variable("U");

		// Create potentials
		// TablePotential X
		ArrayList<Variable> xVariable = new ArrayList<Variable>(1);
		xVariable.add(X);
		TablePotential pX = null;
		try {
			pX = new TablePotential(
					xVariable, PotentialRole.CONDITIONAL_PROBABILITY);
			pX.values[0] = 0.9;  pX.values[1] = 0.1;
		} catch (NotEnoughMemoryException e) {
			fail(e.getMessage());
		}
		// TablePotential YX
		ArrayList<Variable> yxVariables = new ArrayList<Variable>(2);
		yxVariables.add(Y);
		yxVariables.add(X);
		TablePotential pYX = null;
		try {
			pYX = new TablePotential(
					yxVariables, PotentialRole.CONDITIONAL_PROBABILITY);
			pYX.values[0] = 0.2; pYX.values[1] = 0.8; 
			pYX.values[2] = 0.9; pYX.values[3] = 0.1; 
		} catch (NotEnoughMemoryException e) {
			fail(e.getMessage());
		}
		// Utility potential DX
		ArrayList<Variable> dxVariables = new ArrayList<Variable>(2);
		dxVariables.add(D);
		dxVariables.add(X);
		TablePotential pDX = null;
		try {
			pDX = new TablePotential(
					dxVariables, PotentialRole.CONDITIONAL_PROBABILITY);
			pDX.values[0] = 3.0; pDX.values[1] = 1.0; 
			pDX.values[2] = 0.0; pDX.values[3] = 2.0;
			// Set utility potential values:
			pDX.setUtilityVariable(U);
		} catch (NotEnoughMemoryException e) {
			fail(e.getMessage());
		}
		
		// Add potentials. Do not add links because addPotential do it.
		probNet.addPotential(pX);
		probNet.addPotential(pYX);
		probNet.addPotential(pDX);
		
		return probNet;
	}
	
}
