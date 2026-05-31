package anon.commons.packgroupdepgraph;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import anon.commons.digraph.Digraph;
import anon.commons.digraph.Node;
import anon.commons.packdepgraph.Package;

public class PackageGroup extends Node {

	private Set<Package> packages;
	
	public PackageGroup(Digraph<PackageGroup, SuperDependency> d, int id) {
		super(d, id);
		
		this.packages = new HashSet<Package>();
	}
	
	public void addPackage(Package p) {
		packages.add(p);
	}
	
	public List<Package> getPackages() {
		return new ArrayList<Package>(packages);
	}
	
	public String getPackageGroupName() {
		return Integer.toString(id);
	}
	
}
