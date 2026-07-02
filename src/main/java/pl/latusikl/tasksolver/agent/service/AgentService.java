package pl.latusikl.tasksolver.agent.service;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.dto.AgentDefinitionDto;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.exception.AgentNotFoundException;
import pl.latusikl.tasksolver.agent.repository.AgentRepository;
import pl.latusikl.tasksolver.logging.AuditLogger;

@Slf4j
@Service
public class AgentService implements SmartInitializingSingleton
{
	private final AgentRepository agentRepository;
	private final ConversionService conversionService;
	private final AgentResourceLoader agentResourceLoader;
	private final AgentSystemPromptEnricher promptEnricher;
	private final AuditLogger auditLogger;

	private final boolean updateDbDefinitionOnReload;

	public AgentService(final AgentRepository agentRepository,
	                    final ConversionService conversionService,
	                    final AgentResourceLoader agentResourceLoader, final AgentSystemPromptEnricher promptEnricher,
	                    @Value("${ai.agent.update-agents-from-resources:false}") final boolean updateAgentFromResourcesInDb,
	                    final AuditLogger auditLogger)
	{
		this.agentRepository = agentRepository;
		this.conversionService = conversionService;
		this.agentResourceLoader = agentResourceLoader;
		this.promptEnricher = promptEnricher;
		this.updateDbDefinitionOnReload = updateAgentFromResourcesInDb;
		this.auditLogger = auditLogger;
	}

	@Override
	@Transactional
	public void afterSingletonsInstantiated()
	{
		agentResourceLoader.readAgentsFromResources()
		                   .forEach(this::createOrUpdateAgentFromResource);
	}

	private void createOrUpdateAgentFromResource(final AgentDefinitionDto definition)
	{
		agentRepository.findByName(definition.name())
		               .ifPresentOrElse(existingAgent -> {
					               if (updateDbDefinitionOnReload)
					               {
						               refreshExistingAgentFromResource(definition, existingAgent);
					               }
				               },
				               () -> {
					               final AgentEntity newAgent = createAgent(definition);
					               auditLogger.agentLoaded(newAgent, true);
				               }
		               );
	}

	private void refreshExistingAgentFromResource(final AgentDefinitionDto definition, final AgentEntity existingAgent)
	{
		existingAgent.setShortDescription(definition.shortDescription());
		existingAgent.setSystemPrompt(promptEnricher.enrich(definition.systemPromptFile()));
		existingAgent.setToolNames(definition.toolNames());
		existingAgent.setAiModel(definition.aiModel());
		existingAgent.setOperationsLimit(definition.operationsLimit());
		final AgentEntity updatedAgent = agentRepository.save(existingAgent);

		auditLogger.agentLoaded(updatedAgent, false);

	}

	public AgentEntity getByName(final String name)
	{
		return agentRepository.findByName(name)
		                      .orElseThrow(() -> new AgentNotFoundException(name));
	}

	public List<AgentEntity> getAll()
	{
		return agentRepository.findAll();
	}

	public List<AgentEntity> getSubagentAllowed()
	{
		return agentRepository.findAgentEntitiesBySubagentAllowed(true);
	}

	public AgentEntity getById(final UUID agentId)
	{
		return agentRepository.findById(agentId)
		                      .orElseThrow(() -> new AgentNotFoundException(agentId));
	}

	public String getAgentName(final UUID agentId)
	{
		return agentRepository.findById(agentId)
		                      .map(AgentEntity::getName)
		                      .orElseThrow(() -> new AgentNotFoundException(agentId));
	}

	public AgentEntity createAgent(final AgentDefinitionDto definition)
	{
		final AgentEntity agentToSave = conversionService.convert(definition, AgentEntity.class);
		Objects.requireNonNull(agentToSave, "Failed to convert the AgentDefinition to entity!");

		agentToSave.setSystemPrompt(promptEnricher.enrich(agentToSave.getSystemPrompt()));
		final AgentEntity savedAgent = agentRepository.save(agentToSave);

		log.info("Created new agent: {}", savedAgent.getName());
		return savedAgent;
	}
}
