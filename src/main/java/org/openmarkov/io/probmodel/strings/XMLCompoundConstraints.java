package openmarkov.io.networks.xml2.strings;

public enum XMLCompoundConstraints {
	BAYESIAN_NETWORK(0, "BayesianNetwork"),
	DINAMIC_BAYESIAN_NETWORK(1, "DinamicBayesianNetwork"),
	INFLUENCE_DIAGRAM(2, "InfluenceDiagram"),
	MDP(3, "MDP"),
	POMDP(4, "POMDP");
	
	private int type;
	
	private String name;
	
	XMLCompoundConstraints(int type, String name) {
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
