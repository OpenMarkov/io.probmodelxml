package org.openmarkov.io.probmodel.parser;

import org.openmarkov.core.exception.ParserException;
import org.openmarkov.io.probmodel.exception.PGMXParserException;

public class ParserFactory {

	// Enum to define the parser version labels
	private enum Version {
		V02(0, "0.2"),
		V05(1, "0.5");
		
		private int type;
		
		private String label;
		
		Version(int type, String label) {
			this.type = type;
			this.label = label;
		}
		
		public String toString() {
			return label;
		}
		
		public int getType() {
			return type;
		}
		
		public static Version getEnumMember(String auxLabel){
			for (Version number : values()){
				String u = number .toString();
				if (u.equals(auxLabel)){
					return number ;
				} 
			}
			return null;
			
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
    			if (strVersion.startsWith(oneVersion.name())) { 
    			// This means that, for example, 0.5.0 will be equal to 0.5.1,
    			// because last digit is used to correct bugs.
    				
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
    	default:
    		throw new ParserException("The label version: " + strVersion + " , is not defined in ParserFactory.");
    	}
		return reader;
	}

}
