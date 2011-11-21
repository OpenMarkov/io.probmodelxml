package openmarkov.io.networks.xml2.strings;

import java.io.Serializable;

public enum XMLNetworkType implements Serializable {

	BAYESIAN_NETWORK(0, "BayesianNetwork"),
	DBN(1, "DBN"), // Dynamic Bayesian Network
	INFLUENCE_DIAGRAM(2, "InfluenceDiagram"),
	MDP(3, "MDP"), // Markov Decision Process
	POMDP(4, "POMDP"), // Partially Observable Markov Decision Process
	SMM(5,"SMM");// Simple Markov Model
	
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
