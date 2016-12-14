package org.openmarkov.io.probmodel.parser;

import org.openmarkov.core.exception.ParserException;

public class ParserFactory {

	// Enum to define the parser version labels
	private enum Version {
		V02("0.2"),
		V05("0.5");  
		// Extension point in future parser versions.
		
		private String label;
		
		Version(String label) {
			this.label = label;
		}
		
		public String toString() {
			return label;
		}
	}
	
	/**
	 * @param strVersion, read from the PGXML file. <code>String</code>
	 * @return <code>PGMXReader</code>
	 * @throws ParserException 
	 */
	public static PGMXReader getParser(String strVersion) throws ParserException {
		Version version = null;
    	if (strVersion == null) { // Version = 0.2 because it has no version label definition.
    		version = Version.V02;
    	} else {
    		for (Version oneVersion : Version.values()) {
    			if (strVersion.startsWith(oneVersion.toString())) { 
    			// This means that, for example, 0.5.0 will be considered equal to 0.5.1,
    			// because last digit is used to correct bugs. As consequence, both will use the same Parser.
    				
    				version = oneVersion;
    				break;
    			}
    		}
    	}
    	PGMXReader reader = null;
    	switch (version) {
    	case V02:
    		reader = new PGMXReader_0_2();
    		break;
    	case V05:
    		reader = new PGMXReader_0_5();
    		break;
   		// Extension point in future parser versions.
    	default:
    		throw new ParserException("The PGMX version " + strVersion + " is not readable in this OpenMarkov version.");
    	}
		return reader;
	}

}
