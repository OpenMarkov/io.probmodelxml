module org.openmarkov.io.probmodelxml {
	requires org.openmarkov.core;
	requires org.jdom2;
	requires org.apache.commons.io;
	
	
	exports org.openmarkov.io.probmodel.exception;
	exports org.openmarkov.io.probmodel.reader;
	exports org.openmarkov.io.probmodel.writer;
	exports org.openmarkov.io.probmodel.strings;
	
}
