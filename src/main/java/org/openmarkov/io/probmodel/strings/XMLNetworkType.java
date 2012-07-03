/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.io.probmodel.strings;

import java.io.Serializable;

public enum XMLNetworkType implements Serializable {

	BAYESIAN_NETWORK(0, "BayesianNetwork"),
	DBN(1, "DBN"), // Dynamic Bayesian Network
	INFLUENCE_DIAGRAM(2, "InfluenceDiagram"),
	MDP(3, "MDP"), // Markov Decision Process
	POMDP(4, "POMDP"), // Partially Observable Markov Decision Process
	SMM(5,"SMM"),// Simple Markov Model
	DECISION_ANALYSIS_NETWORK(6,"DAN"),// Decision Analysis Network Type
	DEC_POMDP(7,"DEC_POMDP"), // DEC-POMDP
	OOBN(8,"OOBN"), // OOBN
	TUNING_NETWORK(9,"TuningNetwork"); // Tuning network
	private int type;
	
	private String name;
	
	XMLNetworkType(int type, String name) {
		this.type = type;
		this.name = name;
	}
	
	public String toString() {
		return name;
	}
	
	public int getType() {
		return type;
	}
	
}
