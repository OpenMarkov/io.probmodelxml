package org.openmarkov.io.probmodel.newwriter;

import org.jdom2.Element;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeManager;

public class NetworkTypeElement implements XMLDescription {

    private ProbNet probNet;

    public NetworkTypeElement(ProbNet probNet) {
        this.probNet = probNet;
    }

    /**
     * @param probNet
     *            . <code>ProbNet</code>
     * @return <code>String</code>
     */
    protected String getXMLNetworkType(ProbNet probNet) {
        NetworkTypeManager networkTypeManager = new NetworkTypeManager();
        return networkTypeManager.getName(probNet.getNetworkType());
    }

    @Override
    public Element getXMLDescription() {
        String networkTypeManager = getXMLNetworkType(probNet);

        return null;
    }
}
