package anon.commons.packgroupdepgraph;

import java.util.List;

import anon.commons.callgraph.CallGraph;
import anon.commons.digraph.Digraph;
import anon.commons.packdepgraph.AppPackage;
import anon.commons.packdepgraph.Dependency;
import anon.commons.packdepgraph.PackDepGraph;
import anon.commons.packdepgraph.Package;

public class PackGroupDepGraph extends Digraph<PackageGroup,SuperDependency> {
	
	private PackGroupDepGraph() {
	}
	
	public static PackGroupDepGraph buildFromPackDepGraph(PackDepGraph pdg, CallGraph cg) {
		assert pdg != null;
		
		PackGroupDepGraph cdg = new PackGroupDepGraph();
		
		for (Package p1 : pdg.getApplicationPacks()) {
			int id1 = PackageGroupIndex.INDEX.get(p1.getSignature());
			
			PackageGroup c1 = cdg.getNodeById(id1);
			if (c1 == null) {
				c1 = new PackageGroup(cdg, id1);
				cdg.addNode(c1);
			}
			c1.addPackage(p1);
			
			for (Dependency d : pdg.getDependenciesFrom(p1.id)) {
				Package p2 = d.tgt;
				
				if (p2 instanceof AppPackage) {
					int id2 = PackageGroupIndex.INDEX.get(p2.getSignature());
					
					PackageGroup c2 = cdg.getNodeById(id2);
					if (c2 == null) {
						c2 = new PackageGroup(cdg, id2);
						cdg.addNode(c2);
					}
					c2.addPackage(p2);
					
					SuperDependency sd = cdg.getOutgoingEdge(c1, c2);
					if (sd == null) {
						sd = new SuperDependency(c1, c2);
						cdg.addEdge(sd);
					}
					sd.addDependency(d);
				}
			}
		}
		
		return cdg;
	}
	
	public int getNumOfClusters() {
		return getNumOfNodes();
	}
	
	public List<PackageGroup> getClusters() {
		return getNodes(null);
	}
	
	public List<SuperDependency> getSuperdependenciesFrom(PackageGroup c) {
		return getOutgoingEdgesFrom(c);
	}
	
	public SuperDependency getSuperdependencyBetween(PackageGroup c1, PackageGroup c2) {
		return getOutgoingEdge(c1, c2);
	}
	
	public PackageGroup getContainingCluster(Package p) {
		for (PackageGroup c : getNodes(null)) {
			if (c.getPackages().contains(p))
				return c;
		}
		
		return null;
	}
		
}
