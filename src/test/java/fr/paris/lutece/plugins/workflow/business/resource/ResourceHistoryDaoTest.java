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
package fr.paris.lutece.plugins.workflow.business.resource;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.icon.IIconDAO;
import fr.paris.lutece.plugins.workflowcore.business.icon.Icon;
import fr.paris.lutece.plugins.workflowcore.business.resource.IResourceHistoryDAO;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceHistory;
import fr.paris.lutece.plugins.workflowcore.business.state.IStateDAO;
import fr.paris.lutece.plugins.workflowcore.business.state.State;
import fr.paris.lutece.plugins.workflowcore.business.workflow.IWorkflowDAO;
import fr.paris.lutece.plugins.workflowcore.business.workflow.Workflow;
import fr.paris.lutece.plugins.workflowcore.service.action.IActionService;
import fr.paris.lutece.test.LuteceTestCase;
import jakarta.inject.Inject;

/**
 * Order of the history of a resource
 */
public class ResourceHistoryDaoTest extends LuteceTestCase
{
    private static final String RESOURCE_TYPE = "HISTORY_ORDER_TEST";
    private static final int ID_RESOURCE = 1;
    private static final Timestamp DATE = Timestamp.valueOf( "2026-12-31 01:01:11" );
    private static final Timestamp NEXT_SECOND = Timestamp.valueOf( "2026-12-31 01:01:12" );

    @Inject
    private IResourceHistoryDAO _dao;
    @Inject
    private IActionService _actionService;
    @Inject
    private IStateDAO _stateDAO;
    @Inject
    private IWorkflowDAO _workflowDAO;
    @Inject
    private IIconDAO _iconDAO;
    private final List<Integer> _listCreated = new ArrayList<>( );
    private Icon _icon;
    private Workflow _workflow;
    private State _state;
    private Action _action;

    @BeforeEach
    protected void createWorkflow( )
    {
        _icon = new Icon( );
        _icon.setName( "icon" );
        _iconDAO.insert( _icon );

        _workflow = new Workflow( );
        _workflow.setName( "wf history order" );
        _workflow.setCreationDate( DATE );
        _workflow.setDescription( "strDescription" );
        _workflow.setEnabled( true );
        _workflow.setWorkgroup( "group" );
        _workflowDAO.insert( _workflow );

        _state = new State( );
        _state.setName( "state" );
        _state.setDescription( "strDescription" );
        _state.setIcon( _icon );
        _state.setInitialState( false );
        _state.setRequiredWorkgroupAssigned( false );
        _state.setWorkflow( _workflow );
        _state.setOrder( 1 );
        _stateDAO.insert( _state );

        _action = new Action( );
        _action.setName( "action" );
        _action.setDescription( "strDescription" );
        _action.setIcon( _icon );
        _action.setListIdStateBefore( List.of( _state.getId( ) ) );
        _action.setStateAfter( _state );
        _action.setWorkflow( _workflow );
        _action.setOrder( 0 );
        _actionService.create( _action );
    }

    @AfterEach
    protected void removeWorkflow( )
    {
        _listCreated.forEach( _dao::delete );
        _actionService.remove( _action.getId( ) );
        _stateDAO.delete( _state.getId( ) );
        _workflowDAO.delete( _workflow.getId( ) );
        _iconDAO.delete( _icon.getId( ) );
    }

    /**
     * The actions of the same second are given from the last one to the first one
     */
    @Test
    public void testActionsOfTheSameSecond( )
    {
        int nFirst = create( DATE );
        int nSecond = create( DATE );
        int nThird = create( DATE );

        assertEquals( List.of( nThird, nSecond, nFirst ), ids( _dao.selectByResource( ID_RESOURCE, RESOURCE_TYPE, _workflow.getId( ) ) ) );
        assertEquals( List.of( nThird, nSecond, nFirst ), ids( _dao.selectByAction( _action.getId( ) ) ) );
    }

    /**
     * The date is still the first criterion
     */
    @Test
    public void testDateBeforeId( )
    {
        int nLast = create( NEXT_SECOND );
        int nBefore = create( DATE );

        assertEquals( List.of( nLast, nBefore ), ids( _dao.selectByResource( ID_RESOURCE, RESOURCE_TYPE, _workflow.getId( ) ) ) );
        assertEquals( List.of( nLast, nBefore ), ids( _dao.selectByAction( _action.getId( ) ) ) );
    }

    private int create( Timestamp date )
    {
        ResourceHistory history = new ResourceHistory( );
        history.setIdResource( ID_RESOURCE );
        history.setResourceType( RESOURCE_TYPE );
        history.setWorkFlow( _workflow );
        history.setAction( _action );
        history.setCreationDate( date );
        history.setUserAccessCode( "admin" );
        _dao.insert( history );
        _listCreated.add( history.getId( ) );

        return history.getId( );
    }

    private static List<Integer> ids( List<ResourceHistory> listHistory )
    {
        return listHistory.stream( ).map( ResourceHistory::getId ).collect( Collectors.toList( ) );
    }
}
