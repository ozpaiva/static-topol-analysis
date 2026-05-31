package anon.commons.packdepgraph;

import anon.commons.digraph.Digraph;

public class AppPackage extends Package {
	
	public AppPackage(
			Digraph<Package, Dependency> d, 
			int id, 
			String signature, 
			String classloader) {
		super(d, id, signature, classloader);
	}
	
}
