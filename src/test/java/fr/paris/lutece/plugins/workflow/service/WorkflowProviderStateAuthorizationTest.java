/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.workflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflow.business.resource.ResourceWorkflowDAO;
import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.icon.IIconDAO;
import fr.paris.lutece.plugins.workflowcore.business.icon.Icon;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflow;
import fr.paris.lutece.plugins.workflowcore.business.state.IStateDAO;
import fr.paris.lutece.plugins.workflowcore.business.state.State;
import fr.paris.lutece.plugins.workflowcore.business.workflow.IWorkflowDAO;
import fr.paris.lutece.plugins.workflowcore.business.workflow.Workflow;
import fr.paris.lutece.plugins.workflowcore.service.action.IActionService;
import fr.paris.lutece.portal.business.rbac.RBAC;
import fr.paris.lutece.portal.business.rbac.RBACHome;
import fr.paris.lutece.portal.business.rbac.RBACRole;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.test.LuteceTestCase;
import jakarta.inject.Inject;

/**
 * The actions of a resource require the permission VIEW on its current state, as its display does (W05-1)
 */
public class WorkflowProviderStateAuthorizationTest extends LuteceTestCase
{
    private static final String RESOURCE_TYPE = "WF_PROVIDER_STATE_AUTH_TEST";
    private static final int ID_RESOURCE = 1;
    private static final String ROLE_ACTIONS = "junit_wf_actions";
    private static final String ROLE_STATES = "junit_wf_states";

    @Inject
    private WorkflowProvider _provider;
    @Inject
    private IActionService _actionService;
    @Inject
    private ResourceWorkflowDAO _resourceWorkflowDAO;
    @Inject
    private IStateDAO _stateDAO;
    @Inject
    private IWorkflowDAO _workflowDAO;
    @Inject
    private IIconDAO _iconDAO;
    private Icon _icon;
    private Workflow _workflow;
    private State _state;
    private Action _action;
    private ResourceWorkflow _resourceWorkflow;
    private final List<RBAC> _listRbac = new ArrayList<>( );

    @BeforeEach
    protected void createWorkflow( )
    {
        _icon = new Icon( );
        _icon.setName( "icon" );
        _iconDAO.insert( _icon );

        _workflow = new Workflow( );
        _workflow.setName( "wf provider state auth" );
        _workflow.setCreationDate( WorkflowUtils.getCurrentTimestamp( ) );
        _workflow.setDescription( "strDescription" );
        _workflow.setEnabled( true );
        _workflow.setWorkgroup( "all" );
        _workflowDAO.insert( _workflow );

        _state = new State( );
        _state.setName( "state" );
        _state.setDescription( "strDescription" );
        _state.setIcon( _icon );
        _state.setInitialState( true );
        _state.setRequiredWorkgroupAssigned( false );
        _state.setWorkflow( _workflow );
        _state.setOrder( 1 );
        _stateDAO.insert( _state );

        _action = new Action( );
        _action.setName( "manual action" );
        _action.setDescription( "strDescription" );
        _action.setIcon( _icon );
        _action.setListIdStateBefore( List.of( _state.getId( ) ) );
        _action.setStateAfter( _state );
        _action.setWorkflow( _workflow );
        _action.setOrder( 0 );
        _actionService.create( _action );

        _resourceWorkflow = new ResourceWorkflow( );
        _resourceWorkflow.setIdResource( ID_RESOURCE );
        _resourceWorkflow.setResourceType( RESOURCE_TYPE );
        _resourceWorkflow.setState( _state );
        _resourceWorkflow.setWorkFlow( _workflow );
        _resourceWorkflowDAO.insert( _resourceWorkflow );

        _listRbac.add( rbac( ROLE_ACTIONS, Action.RESOURCE_TYPE ) );
        _listRbac.add( rbac( ROLE_STATES, State.RESOURCE_TYPE ) );
    }

    @AfterEach
    protected void removeWorkflow( )
    {
        _listRbac.forEach( rbac -> RBACHome.remove( rbac.getRBACId( ) ) );
        _resourceWorkflowDAO.delete( _resourceWorkflow );
        _actionService.remove( _action.getId( ) );
        _stateDAO.delete( _state.getId( ) );
        _iconDAO.delete( _icon.getId( ) );
        _workflowDAO.delete( _workflow.getId( ) );
    }

    private static RBAC rbac( String strRole, String strResourceType )
    {
        RBAC rbac = new RBAC( );
        rbac.setRoleKey( strRole );
        rbac.setResourceTypeKey( strResourceType );
        rbac.setResourceId( RBAC.WILDCARD_RESOURCES_ID );
        rbac.setPermissionKey( RBAC.WILDCARD_PERMISSIONS_KEY );
        return RBACHome.create( rbac );
    }

    private static AdminUser agent( String... roles )
    {
        AdminUser user = new AdminUser( );
        user.setUserLevel( 1 );
        java.util.HashMap<String, RBACRole> mapRoles = new java.util.HashMap<>( );
        for ( String strRole : roles )
        {
            mapRoles.put( strRole, new RBACRole( strRole, strRole ) );
        }
        user.setRoles( mapRoles );
        return user;
    }

    @Test
    public void testActionRefusedWithoutThePermissionOnTheState( )
    {
        AdminUser user = agent( ROLE_ACTIONS );

        assertFalse( _provider.canProcessAction( ID_RESOURCE, RESOURCE_TYPE, _action.getId( ), null, user ) );
        assertEquals( 0, _provider.getActions( ID_RESOURCE, RESOURCE_TYPE, List.of( _action ), user ).size( ) );
        assertEquals( 0, _provider.getActions( RESOURCE_TYPE, new java.util.HashMap<>( Map.of( ID_RESOURCE, List.of( _action ) ) ), user )
                .get( ID_RESOURCE ).size( ) );
    }

    @Test
    public void testActionAllowedWithThePermissionsOnTheActionAndTheState( )
    {
        AdminUser user = agent( ROLE_ACTIONS, ROLE_STATES );

        assertTrue( _provider.canProcessAction( ID_RESOURCE, RESOURCE_TYPE, _action.getId( ), null, user ) );
        assertEquals( 1, _provider.getActions( ID_RESOURCE, RESOURCE_TYPE, List.of( _action ), user ).size( ) );
    }
}
