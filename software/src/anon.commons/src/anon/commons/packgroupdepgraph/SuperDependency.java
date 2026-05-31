package anon.commons.packgroupdepgraph;

import java.util.HashSet;
import java.util.Set;

import anon.commons.digraph.Edge;
import anon.commons.packdepgraph.Dependency;

public class SuperDependency extends Edge<PackageGroup> {
	
	private Set<Dependency> dependencies;
	
	public SuperDependency(PackageGroup src, PackageGroup tgt) {
		super(src, tgt);
		
		dependencies = new HashSet<Dependency>();
	}
	
	public void addDependency(Dependency d) {
		dependencies.add(d);
	}
	
	public int getCallCount() {
		int result = 0;
		
		for (Dependency d : dependencies)
			result += d.getCallCount();
		
		return result;
	}
	
}
