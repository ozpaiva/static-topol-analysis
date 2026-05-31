package anon.commons.packdepgraph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import anon.commons.callgraph.CallGraph;
import anon.commons.callgraph.Method;
import anon.commons.digraph.Digraph;

public class PackDepGraph extends Digraph<Package, Dependency> {
	
	private PackDepGraph() {
	}
	
	public static PackDepGraph buildFromCallGraph(CallGraph cg) {
		assert cg != null;
		
		PackDepGraph g = new PackDepGraph();
		
		Map<String,Integer> packIdMap = new HashMap<String,Integer>();

		for (Method m : cg.getAllMethods()) {
			Package p1 = getOrCreatePackage(
					m.getPackageName(), 
					m.getClassLoader(),
					g, packIdMap
					);

			p1.addMethod(m);

			for (Method n : cg.getMethodsCalledByMethod(m)) {
				Package p2 = getOrCreatePackage(
						n.getPackageName(), 
						n.getClassLoader(),
						g, packIdMap
						);

				p2.addMethod(n);

				Dependency d = null;

				if (g.hasEdge(p1.id, p2.id)) {
					d = g.getOutgoingEdge(p1, p2);
				} else {
					d = new Dependency(p1, p2);
					g.addEdge(d);
				}

				d.addCall(cg.getCall(m, n));

			}
		}
		
		return g;
	}
	
	private static Package getOrCreatePackage(
			String sig, 
			String classloader,
			PackDepGraph g,
			Map<String,Integer> packIdMap) {
		Package p = null;
		
		if (packIdMap.containsKey(sig)) {
			p = g.getNodeById(packIdMap.get(sig));
		} else {
			int packId = packIdMap.size();
			
			packIdMap.put(sig, packId);
			
			if ("Application".equals(classloader)) {
				p = new AppPackage(g, packId, sig, classloader);
			} else {
				p = new Package(g, packId, sig, classloader);
			}
			
			g.addNode(p);
		}

		return p;
	}
	
	public int getNumOfPackages() {
		return getNumOfNodes();
	}
	
	public int getNumOfDependencies() {
		return getNumOfEdges();
	}
	
	public boolean hasPackage(int id) {
		return hasNode(id);
	}
	
	public Package getPackById(int id) {
		return getNodeById(id);
	}
	
	public Package getPackBySig(String packSig) {
		assert packSig != null;
		
		List<Package> rs = getNodes(
				(Package p) -> {
					return packSig.equals(p.getSignature());
				}
		);
		
		return rs.size() > 0 ? rs.get(0) : null; 
	}
	
	public List<Package> searchPacks(String searchString) {
		assert searchString != null;
		
		return getNodes(
				(Package p) -> {
					return p.getSignature().contains(searchString);
				}
		);
	}
	
	public Dependency getDependencyBetween(int srcId, int tgtId) {
		assert hasNode(srcId);
		assert hasNode(tgtId);
		
		return getOutgoingEdge(getNodeById(srcId), getNodeById(tgtId));
	}
	
	public List<Package> getAllPackages() {
		List<Package> r = getNodes(null);
		
		Collections.sort(
				r, 
				new Comparator<Package>() {
					@Override
					public int compare(Package o1, Package o2) {
						return Integer.compare(o1.id, o2.id);
					}
				}
		);
		
		return r;
	}
	
	public List<Package> getSystemPacks() {
		return getNodes(
				(Package p) -> {
					return !"Application".equals(p.getClassloader());
				}
		);
	}
	
	public List<Package> getApplicationPacks() {
		return getNodes(
				(Package p) -> {
					return "Application".equals(p.getClassloader());
				}
		);
	}
	
	public List<Package> getPacksOnWhichDepends(int packageId) {
		List<Package> result = new ArrayList<Package>();
		
		for (Dependency d : getDependenciesFrom(packageId))
			result.add(d.tgt);
			
		return result;
	}
	
	public List<Dependency> getDependenciesFrom(int packageId) {
		assert hasNode(packageId);
		
		return getOutgoingEdgesFrom(getNodeById(packageId));
	}
	
	public List<Package> getDependentPacksFrom(int packageId) {
		assert hasNode(packageId);
		
		List<Package> result = new ArrayList<Package>();
		
		for (Dependency d : getDependenciesOn(packageId))
			result.add(d.src);
			
		return result;
	}
	
	public List<Dependency> getDependenciesOn(int packageId) {
		assert hasNode(packageId);
		
		return getIncomingEdgesInto(getNodeById(packageId));
	}
}
