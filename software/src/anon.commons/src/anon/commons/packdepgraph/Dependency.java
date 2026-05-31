package anon.commons.packdepgraph;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import anon.commons.callgraph.Call;
import anon.commons.digraph.Edge;

public class Dependency extends Edge<Package> {
	
	private Set<Call> calls;
	
	public Dependency(Package src, Package tgt) {
		super(src, tgt);
		
		calls = new HashSet<Call>();
	}
	
	public boolean hasCall(Call c) {
		assert c != null;
		
		return calls.contains(c);
	}
	
	public int getCallCount() {
		return calls.size();
	}
	
	public List<Call> getCalls() {
		List<Call> result = new ArrayList<Call>();
		
		for (Call c : calls)
			result.add(c);
		
		return result;
	}
	
	public void addCall(Call c) {
		calls.add(c);
	}
	
}
